package io.github.mcseere.mcpackage.common.service;

import io.github.mcseere.mcpackage.api.ProviderException;
import io.github.mcseere.mcpackage.api.ProviderException.Reason;
import io.github.mcseere.mcpackage.api.model.InstalledPackage;
import io.github.mcseere.mcpackage.api.model.PackageVersion;
import io.github.mcseere.mcpackage.common.Failures;
import io.github.mcseere.mcpackage.common.ai.FileChoice;
import io.github.mcseere.mcpackage.common.ai.FileSelection;
import io.github.mcseere.mcpackage.common.ai.FileSelector;
import io.github.mcseere.mcpackage.common.ai.JarChoices;
import io.github.mcseere.mcpackage.common.service.UpdateReport.Entry;
import io.github.mcseere.mcpackage.common.service.UpdateReport.Status;
import io.github.mcseere.mcpackage.common.descriptor.JarDescriptorReader;
import io.github.mcseere.mcpackage.common.state.PackageStates;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.time.Clock;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CompletableFuture;

/**
 * Downloads the new jar of every outdated package into the update folder.
 *
 * @param store            Where the records are kept.
 * @param pluginsDirectory The server's plugins folder.
 * @param updateDirectory  The update folder.
 * @param clock            The clock update times are read from.
 * @param selector         Asks the AI which of a new version's jars to download.
 */
record UpdateApplier(PackageStates store, Path pluginsDirectory, Path updateDirectory, Clock clock,
                     FileSelector selector) {

    /**
     * The folder inside the update folder where a download is checked. Only jars directly in the update
     * folder are swapped in.
     */
    private static final String INCOMING = "incoming";

    /**
     * Asks the AI once about every outdated package with several jars,
     * then downloads each one's file.
     *
     * @param checks Every package's check, in record order.
     * @return A future completing with one entry per package, in record order.
     */
    CompletableFuture<List<Entry>> apply(List<UpdateCheck> checks) {
        List<FileChoice> questions = new ArrayList<>();
        List<Integer> asked = new ArrayList<>();
        for (int i = 0; i < checks.size(); i++) {
            UpdateCheck check = checks.get(i);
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
                UpdateCheck check = checks.get(i);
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
    private CompletableFuture<Entry> download(UpdateCheck check, String chosen, String note) {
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
        String installedName = installedName(record);
        // A null file name lets the provider give the jar its static, version-free name.
        return check.provider().download(record.projectId(), latest.versionId(), file, this.updateDirectory.resolve(INCOMING), null)
                .thenApply(download -> {
                    String fileName = stage(download.file(), installedName);
                    this.store.record(new InstalledPackage(record.platform(), record.projectId(),
                            download.versionId(), download.version(), fileName,
                            Instant.now(this.clock).toString()));
                    String renamed = fileName.equals(record.fileName()) ? ""
                            : "renamed from " + record.fileName() + " to " + fileName + "; ";
                    return new Entry(record, latest.version(), Status.UPDATED,
                            how + renamed + "staged in the update folder"
                            + DownloadCheck.describe(download) + "; applies on the next restart");
                })
                .exceptionally(failure -> new Entry(record, latest.version(), Status.FAILED, Failures.message(failure)));
    }

    /**
     * Reads the plugin name the recorded jar declares, in the plugins folder or still staged.
     *
     * @param record The package's record.
     * @return The name; empty when it cannot be read.
     */
    private String installedName(InstalledPackage record) {
        return JarDescriptorReader.name(this.pluginsDirectory.resolve(record.fileName()))
                .or(() -> JarDescriptorReader.name(this.updateDirectory.resolve(record.fileName())))
                .orElse("");
    }

    /**
     * Moves a checked download into the update folder. A jar of another plugin is refused, because the swap
     * would delete that plugin's own jar.
     *
     * @param download      The downloaded jar.
     * @param installedName The plugin it has to be; empty when unknown.
     * @return The jar's file name.
     */
    private String stage(Path download, String installedName) {
        String declared = JarDescriptorReader.name(download).orElse("");
        String fileName = download.getFileName().toString();
        try {
            if (!installedName.isEmpty() && !installedName.equalsIgnoreCase(declared)) {
                Files.delete(download);
                throw new ProviderException(Reason.INVALID_RESPONSE, "the new jar holds "
                        + (declared.isEmpty() ? "no plugin" : "the plugin " + declared) + " instead of " + installedName
                        + ", so it was discarded");
            }
            Files.move(download, this.updateDirectory.resolve(fileName), StandardCopyOption.REPLACE_EXISTING);
            return fileName;
        } catch (IOException e) {
            throw new ProviderException(Reason.STORAGE, "Could not stage " + fileName + ": " + e.getMessage(), e);
        }
    }
}
