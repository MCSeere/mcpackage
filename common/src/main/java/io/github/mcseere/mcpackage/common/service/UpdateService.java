package io.github.mcseere.mcpackage.common.service;

import io.github.mcseere.mcpackage.api.model.InstalledPackage;
import io.github.mcseere.mcpackage.common.Failures;
import io.github.mcseere.mcpackage.common.ai.FileSelector;
import io.github.mcseere.mcpackage.common.provider.ProviderRegistry;
import io.github.mcseere.mcpackage.common.service.UpdateReport.Entry;
import io.github.mcseere.mcpackage.common.service.UpdateReport.Status;
import io.github.mcseere.mcpackage.common.state.LatestVersions;
import io.github.mcseere.mcpackage.common.state.PackageStates;

import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Clock;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.function.Function;

/**
 * Checks every recorded package for a newer version and, when asked, downloads
 * it.
 *
 * <p>Before either phase, each record is compared with the version its jar
 * in {@code plugins/} declares: a jar replaced by hand rewrites its record to
 * the jar's version first, so the check starts from what the server really
 * runs.</p>
 *
 * <p>A run has two phases. The first checks every record against its
 * platform's latest version and keeps only the outdated ones; nothing is sent
 * to an AI while checking, so {@code /package update check} and an up-to-date
 * server cost no tokens. The second asks the configured AI, in one request,
 * which jar each outdated package downloads — only those whose new version has
 * more than one jar, together with the file name each runs now — and then
 * downloads the chosen files. Where the AI is not configured or chooses
 * nothing usable, the first jar is taken and the entry says why.</p>
 *
 * <p>A newer jar is written to the update folder under its static name, the
 * plugin's own name with no version in it, and the record takes that name; the
 * jar is swapped in on the next restart and the running plugin is never
 * touched. A record still carrying an older, versioned file name is moved to
 * the static one by the same update. Packages are checked and
 * downloaded one after another rather than all at once, to stay inside the
 * platforms' rate limits, and one failing does not stop the rest.</p>
 */
public final class UpdateService {

    /**
     * The providers in use.
     */
    private final ProviderRegistry registry;

    /**
     * Where the records are kept.
     */
    private final PackageStates store;

    /**
     * The server's plugins folder.
     */
    private final Path pluginsDirectory;

    /**
     * The update folder.
     */
    private final Path updateDirectory;

    /**
     * Compares each record with its jar before the check.
     */
    private final RecordSync sync;

    /**
     * Downloads what the check found outdated.
     */
    private final UpdateApplier applier;

    /**
     * Completes the notes before the check.
     */
    private final NoteService notes;

    /**
     * Compares with the database, and saves what a platform names as newest.
     */
    private final NewestVersions newest;

    /**
     * Builds the service.
     *
     * @param registry         The providers in use.
     * @param store            Where the records are kept.
     * @param pluginsDirectory The server's plugins folder, where each installed jar's version is read.
     * @param updateDirectory  The update folder.
     * @param clock            The clock update times are read from.
     * @param selector         Asks the AI which of a new version's jars to download.
     * @param notes            Completes the notes a person or an agent wrote.
     * @param latest           The newest versions all servers share.
     */
    public UpdateService(ProviderRegistry registry, PackageStates store, Path pluginsDirectory, Path updateDirectory,
                         Clock clock, FileSelector selector, NoteService notes, LatestVersions latest) {
        this.registry = registry;
        this.store = store;
        this.pluginsDirectory = pluginsDirectory;
        this.updateDirectory = updateDirectory;
        this.notes = notes;
        this.newest = new NewestVersions(latest, pluginsDirectory);
        this.sync = new RecordSync(store, pluginsDirectory, updateDirectory);
        this.applier = new UpdateApplier(store, pluginsDirectory, updateDirectory, clock, selector);
    }

    /**
     * Checks every plugin with a note, away from the calling thread. Notes in free words are read by the
     * agent first.
     *
     * @param apply True to download newer versions, false to only report them.
     * @return A future completing with the report; it never fails.
     */
    public CompletableFuture<UpdateReport> update(boolean apply) {
        return CompletableFuture.supplyAsync(this.notes::complete)
                .thenCompose(Function.identity())
                .thenComposeAsync(unclear -> start(apply, unclear))
                .exceptionally(failure -> new UpdateReport(apply, List.of(), List.of(), Failures.message(failure)));
    }

    /**
     * Checks every recorded package, reading the records on the calling thread.
     *
     * @param apply   True to download newer versions, false to only report them.
     * @param unclear What the notes that cannot be used are missing.
     * @return A future completing with the report.
     */
    private CompletableFuture<UpdateReport> start(boolean apply, List<String> unclear) {
        List<InstalledPackage> records = this.store.all();
        // Before any check: a jar replaced by hand brings its record up to date first.
        List<InstalledPackage> synced = new ArrayList<>(records.size());
        List<String> notes = new ArrayList<>(records.size());
        for (InstalledPackage record : records) {
            if (!isHere(record)) {
                synced.add(record);
                notes.add("");
                continue;
            }
            RecordSync.Synced result = this.sync.sync(record);
            synced.add(result.record());
            notes.add(result.note());
        }
        List<UpdateCheck> checks = new ArrayList<>();
        CompletableFuture<Void> chain = CompletableFuture.completedFuture(null);
        for (InstalledPackage record : synced) {
            chain = chain.thenCompose(ignored -> isHere(record) ? UpdateCheck.of(record, this.registry)
                    : CompletableFuture.completedFuture(UpdateCheck.missing(record))).thenAccept(checks::add);
        }
        return chain.thenAccept(done -> checks.replaceAll(this.newest.compare())).thenCompose(done -> apply ? this.applier.apply(checks) : CompletableFuture.completedFuture(checks.stream()
                        .map(c -> c.outdated() ? new Entry(c.record(), c.latest().version(), Status.AVAILABLE, "") : c.entry())
                        .toList()))
                .thenApply(entries -> new UpdateReport(apply, withNotes(entries, notes), unclear, ""));
    }

    /**
     * Tells whether the recorded jar is on this server. A record alone, such as
     * one a person wrote by hand, never brings a jar here.
     *
     * @param record The record.
     * @return True when the jar is in the plugins folder or staged in the update folder.
     */
    private boolean isHere(InstalledPackage record) {
        String fileName = record.fileName();
        return PluginsFolder.isPlainJarName(fileName)
                && (Files.isRegularFile(this.pluginsDirectory.resolve(fileName))
                || Files.isRegularFile(this.updateDirectory.resolve(fileName)));
    }

    /**
     * Puts each record's sync note in front of its entry's message.
     *
     * @param entries The entries, in record order.
     * @param notes   The notes, in record order.
     * @return The entries with their notes.
     */
    private static List<Entry> withNotes(List<Entry> entries, List<String> notes) {
        List<Entry> noted = new ArrayList<>(entries.size());
        for (int i = 0; i < entries.size(); i++) {
            Entry entry = entries.get(i);
            String note = (i < notes.size()) ? notes.get(i) : "";
            noted.add(note.isEmpty() ? entry
                    : new Entry(entry.installed(), entry.latest(), entry.status(), (note + entry.message()).strip()
                            .replaceAll(";$", "")));
        }
        return noted;
    }
}
