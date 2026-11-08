package io.github.mcseere.mcpackage.common.service;

import io.github.mcseere.mcpackage.api.IPlatformProvider;
import io.github.mcseere.mcpackage.api.model.InstalledPackage;
import io.github.mcseere.mcpackage.api.model.PackageVersion;
import io.github.mcseere.mcpackage.common.Failures;
import io.github.mcseere.mcpackage.common.ai.FileChoice;
import io.github.mcseere.mcpackage.common.ai.FileSelection;
import io.github.mcseere.mcpackage.common.ai.FileSelector;
import io.github.mcseere.mcpackage.common.ai.JarChoices;
import io.github.mcseere.mcpackage.common.provider.ProviderRegistry;
import io.github.mcseere.mcpackage.common.service.UpdateReport.Entry;
import io.github.mcseere.mcpackage.common.service.UpdateReport.Status;
import io.github.mcseere.mcpackage.common.state.PackageStates;
import io.github.mcseere.mcpackage.common.version.VersionComparator;

import java.nio.file.Path;
import java.time.Clock;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.CompletableFuture;

/**
 * Checks every recorded package for a newer version and, when asked, downloads
 * it.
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
     * The state files.
     */
    private final PackageStates store;

    /**
     * The server's update folder.
     */
    private final Path updateDirectory;

    /**
     * The clock update times are read from.
     */
    private final Clock clock;

    /**
     * Asks the AI which of a new version's jars to download.
     */
    private final FileSelector selector;

    /**
     * Builds the service with no AI: a new version's first jar is downloaded.
     *
     * @param registry        The providers in use.
     * @param store           The state files.
     * @param updateDirectory The server's update folder.
     * @param clock           The clock update times are read from.
     */
    public UpdateService(ProviderRegistry registry, PackageStates store, Path updateDirectory, Clock clock) {
        this(registry, store, updateDirectory, clock, FileSelector.none("no AI is set up"));
    }

    /**
     * Builds the service.
     *
     * @param registry        The providers in use.
     * @param store           The state files.
     * @param updateDirectory The server's update folder.
     * @param clock           The clock update times are read from.
     * @param selector        Asks the AI which of a new version's jars to download.
     */
    public UpdateService(ProviderRegistry registry, PackageStates store, Path updateDirectory, Clock clock,
                         FileSelector selector) {
        this.registry = registry;
        this.store = store;
        this.updateDirectory = updateDirectory;
        this.clock = clock;
        this.selector = selector;
    }

    /**
     * Checks every recorded package.
     *
     * @param apply True to download newer versions, false to only report them.
     * @return A future completing with the report; it never fails.
     */
    public CompletableFuture<UpdateReport> update(boolean apply) {
        List<InstalledPackage> records;
        try {
            records = this.store.all();
        } catch (IllegalStateException e) {
            return CompletableFuture.completedFuture(new UpdateReport(apply, List.of(), e.getMessage()));
        }
        List<Check> checks = new ArrayList<>();
        CompletableFuture<Void> chain = CompletableFuture.completedFuture(null);
        for (InstalledPackage record : records) {
            chain = chain.thenCompose(ignored -> check(record)).thenAccept(checks::add);
        }
        return chain.thenCompose(done -> apply ? apply(checks) : CompletableFuture.completedFuture(checks.stream()
                        .map(c -> c.outdated() ? new Entry(c.record(), c.latest().version(), Status.AVAILABLE, "") : c.entry())
                        .toList()))
                .thenApply(entries -> new UpdateReport(apply, entries, ""));
    }

    /**
     * Phase 1: checks one package against its platform's latest version.
     *
     * @param record The package's record.
     * @return A future completing with the check; it never fails.
     */
    private CompletableFuture<Check> check(InstalledPackage record) {
        Optional<IPlatformProvider> provider = this.registry.get(record.platform());
        if (provider.isEmpty()) {
            return CompletableFuture.completedFuture(Check.done(new Entry(record, "", Status.SKIPPED,
                    record.platform().displayName() + " is disabled in config.yml")));
        }
        return provider.get().latestVersion(record.projectId())
                .thenApply(latest -> isNewer(latest, record)
                        ? new Check(record, provider.get(), latest, null)
                        : Check.done(new Entry(record, latest.version(), Status.UP_TO_DATE, "")))
                .exceptionally(failure -> Check.done(new Entry(record, "", Status.FAILED, Failures.message(failure))));
    }

    /**
     * Phase 2: asks the AI once about every outdated package with several jars,
     * then downloads each one's file.
     *
     * @param checks Every package's check, in record order.
     * @return A future completing with one entry per package, in record order.
     */
    private CompletableFuture<List<Entry>> apply(List<Check> checks) {
        List<FileChoice> questions = new ArrayList<>();
        List<Integer> asked = new ArrayList<>();
        for (int i = 0; i < checks.size(); i++) {
            Check check = checks.get(i);
            if (check.outdated() && JarChoices.needsChoice(check.latest())) {
                questions.add(JarChoices.choice(check.latest(), check.record().fileName()));
                asked.add(i);
            }
        }
        CompletableFuture<FileSelection> answered = questions.isEmpty()
                ? CompletableFuture.completedFuture(FileSelection.none(0, ""))
                : this.selector.select(questions);
        return answered.thenCompose(selection -> {
            List<Entry> entries = new ArrayList<>();
            CompletableFuture<Void> chain = CompletableFuture.completedFuture(null);
            for (int i = 0; i < checks.size(); i++) {
                Check check = checks.get(i);
                int question = asked.indexOf(i);
                String chosen = (question < 0) ? "" : selection.file(question);
                chain = chain.thenCompose(ignored -> check.outdated()
                                ? download(check, chosen, selection.note())
                                : CompletableFuture.completedFuture(check.entry()))
                        .thenAccept(entries::add);
            }
            return chain.thenApply(done -> List.copyOf(entries));
        });
    }

    /**
     * Downloads one outdated package's new jar into the update folder.
     *
     * @param check  The package's check.
     * @param chosen The jar the AI chose; empty when it was not asked or chose none.
     * @param note   Why the AI chose nothing, when it did not.
     * @return A future completing with its entry; it never fails.
     */
    private CompletableFuture<Entry> download(Check check, String chosen, String note) {
        InstalledPackage record = check.record();
        PackageVersion latest = check.latest();
        List<String> jars = JarChoices.jars(latest);
        if (jars.isEmpty()) {
            return CompletableFuture.completedFuture(new Entry(record, latest.version(), Status.FAILED,
                    "version " + latest.version() + " has no .jar file"));
        }
        String file;
        String how;
        if (jars.size() == 1) {
            file = jars.get(0);
            how = "";
        } else if (!chosen.isEmpty()) {
            file = chosen;
            how = file + " chosen by the AI from " + jars.size() + " jars; ";
        } else {
            file = jars.get(0);
            how = "the AI did not choose (" + (note.isEmpty() ? "no answer" : note) + "), so " + file + " was taken; ";
        }
        // A null file name lets the provider give the jar its static, version-free name.
        return check.provider().download(record.projectId(), latest.versionId(), file, this.updateDirectory, null)
                .thenApply(download -> {
                    String fileName = download.file().getFileName().toString();
                    this.store.record(new InstalledPackage(record.platform(), record.projectId(),
                            download.versionId(), download.version(), fileName,
                            Instant.now(this.clock).toString()));
                    String renamed = fileName.equals(record.fileName()) ? ""
                            : "renamed from " + record.fileName() + " to " + fileName + "; ";
                    return new Entry(record, latest.version(), Status.UPDATED,
                            how + renamed + "staged in the update folder, applies on the next restart");
                })
                .exceptionally(failure -> new Entry(record, latest.version(), Status.FAILED, Failures.message(failure)));
    }

    /**
     * One package after phase 1: either finished, or outdated and waiting for
     * phase 2.
     *
     * @param record   The package's record.
     * @param provider Its provider; null when finished.
     * @param latest   The newer version; null when finished.
     * @param entry    The finished entry; null when outdated.
     */
    private record Check(InstalledPackage record, IPlatformProvider provider, PackageVersion latest, Entry entry) {

        /**
         * Builds a finished check.
         *
         * @param entry The entry.
         * @return The check.
         */
        static Check done(Entry entry) {
            return new Check(entry.installed(), null, null, entry);
        }

        /**
         * Tells whether a newer version waits to be downloaded.
         *
         * @return True when outdated.
         */
        boolean outdated() {
            return this.entry == null;
        }
    }

    /**
     * Decides whether a version replaces the installed one.
     *
     * <p>When both versions read as version numbers the newer number wins.
     * Otherwise any different version id counts as newer, since the platform
     * lists it as its latest.</p>
     *
     * @param latest The newest version the platform lists.
     * @param record The installed record.
     * @return True when it should be offered.
     */
    static boolean isNewer(PackageVersion latest, InstalledPackage record) {
        if (latest.versionId().equals(record.versionId()) || VersionComparator.same(latest.version(), record.version())) {
            return false;
        }
        boolean numbered = latest.version().matches("(?i)v?\\d.*") && record.version().matches("(?i)v?\\d.*");
        return !numbered || VersionComparator.isNewer(latest.version(), record.version());
    }
}
