package io.github.mcseere.mcpackage.common.service;

import io.github.mcseere.mcpackage.api.model.InstalledPackage;
import io.github.mcseere.mcpackage.api.model.PlatformType;
import io.github.mcseere.mcpackage.common.descriptor.JarDescriptorReader;
import io.github.mcseere.mcpackage.common.state.PackageStates;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.CompletableFuture;

/**
 * Uninstalls one package MCPackage recorded.
 *
 * <p>The record is removed first, so if that fails, on a full disk
 * for example, nothing else changes. Then any update staged for the
 * jar is discarded, and a marker of the same name is written to the uninstall
 * folder. The jar itself is not touched here: the server holds every plugin
 * jar open while it runs, so the platform layer deletes each marked jar when
 * the server stops and again when MCPackage next loads, the same passes that
 * apply staged updates. Either way the plugin is gone from the next start.</p>
 */
public final class UninstallService {

    /**
     * The records.
     */
    private final PackageStates store;

    /**
     * The server's plugins folder.
     */
    private final Path pluginsDirectory;

    /**
     * Where updates wait to be swapped in.
     */
    private final Path updateDirectory;

    /**
     * Where markers of jars to delete are written.
     */
    private final Path uninstallDirectory;

    /**
     * Builds the service.
     *
     * @param store              The records.
     * @param pluginsDirectory   The server's plugins folder.
     * @param updateDirectory    Where updates wait to be swapped in.
     * @param uninstallDirectory Where markers of jars to delete are written.
     */
    public UninstallService(PackageStates store, Path pluginsDirectory, Path updateDirectory, Path uninstallDirectory) {
        this.store = store;
        this.pluginsDirectory = pluginsDirectory;
        this.updateDirectory = updateDirectory;
        this.uninstallDirectory = uninstallDirectory;
    }

    /**
     * Uninstalls a package, away from the calling thread, since the records
     * are files.
     *
     * @param platform  The platform it was recorded on.
     * @param projectId The project, compared ignoring case.
     * @return A future completing with the report; it never fails.
     */
    public CompletableFuture<UninstallReport> uninstall(PlatformType platform, String projectId) {
        return CompletableFuture.supplyAsync(() -> uninstallNow(platform, projectId));
    }

    /**
     * Uninstalls a package on the calling thread.
     *
     * @param platform  The platform it was recorded on.
     * @param projectId The project, compared ignoring case.
     * @return The report.
     */
    public UninstallReport uninstallNow(PlatformType platform, String projectId) {
        Optional<InstalledPackage> found;
        try {
            found = this.store.find(platform, projectId);
        } catch (IllegalStateException e) {
            return UninstallReport.failed(platform, projectId, e.getMessage());
        }
        if (found.isEmpty()) {
            return UninstallReport.failed(platform, projectId, "not installed by MCPackage from " + platform.displayName()
                    + elsewhere(platform, projectId) + ". Only plugins MCPackage recorded can be uninstalled with it.");
        }
        InstalledPackage installed = found.get();
        if (PluginsFolder.isPlainJarName(installed.fileName())
                && BuiltInPlugins.holds(this.pluginsDirectory.resolve(installed.fileName()))) {
            return UninstallReport.failed(platform, installed.projectId(),
                    "MCPackage cannot run without it. Use /package update to change its version.");
        }
        try {
            this.store.remove(platform, installed.projectId());
        } catch (RuntimeException e) {
            return UninstallReport.failed(platform, installed.projectId(), "the record could not be removed, so nothing "
                    + "was changed: " + e.getMessage());
        }
        List<String> notes = new ArrayList<>();
        String fileName = installed.fileName();
        if (!PluginsFolder.isPlainJarName(fileName)) {
            notes.add("The record named no plain jar file (" + fileName + "), so no jar is deleted; remove it from the "
                    + "plugins folder yourself.");
            return new UninstallReport(platform, installed.projectId(), true, "removed the record of "
                    + installed.version() + ".", notes);
        }
        Set<String> jars = jarsOf(fileName);
        discardStagedUpdate(fileName, notes);
        List<String> marked = jars.stream().filter(jar -> mark(jar, notes)).toList();
        String message = "removed the record of " + installed.version();
        if (jars.isEmpty()) {
            message += "; no " + fileName + " was in the plugins folder, so nothing else was left to delete.";
        } else if (marked.size() == jars.size()) {
            message += "; " + String.join(", ", marked)
                    + " is deleted when the server stops, so the plugin is gone from the next start.";
        } else {
            message += ", but " + String.join(", ", jars) + " could not be marked for deletion.";
        }
        return new UninstallReport(platform, installed.projectId(), true, message, notes);
    }

    /**
     * Lists the jars in the plugins folder that hold the plugin. A renaming
     * update already gave the record the new name while the server still runs the
     * old jar, so the plugin's own name is compared too.
     *
     * @param fileName The recorded file name.
     * @return The file names.
     */
    private Set<String> jarsOf(String fileName) {
        Set<String> jars = new LinkedHashSet<>();
        Path installed = this.pluginsDirectory.resolve(fileName);
        if (Files.exists(installed)) {
            jars.add(fileName);
        }
        JarDescriptorReader.name(installed).or(() -> JarDescriptorReader.name(this.updateDirectory.resolve(fileName)))
                .ifPresent(name -> InstalledPlugins.jarsNamed(name, this.pluginsDirectory)
                        .forEach(jar -> jars.add(jar.getFileName().toString())));
        return jars;
    }

    /**
     * Names another platform that records the same project id, as a hint.
     *
     * @param platform  The platform asked for.
     * @param projectId The project.
     * @return ", but it is recorded on {Platform}" or empty.
     */
    private String elsewhere(PlatformType platform, String projectId) {
        try {
            return this.store.all().stream()
                    .filter(r -> r.platform() != platform && r.projectId().equalsIgnoreCase(projectId))
                    .findFirst()
                    .map(r -> " (it is recorded on " + r.platform().displayName() + ": /package uninstall "
                            + r.platform().id() + " " + r.projectId() + ")")
                    .orElse("");
        } catch (IllegalStateException e) {
            return "";
        }
    }

    /**
     * Deletes an update staged under the jar's name, so it is never swapped in.
     *
     * @param fileName The jar's file name.
     * @param notes    Where the outcome is noted.
     */
    private void discardStagedUpdate(String fileName, List<String> notes) {
        Path staged = this.updateDirectory.resolve(fileName);
        try {
            if (Files.deleteIfExists(staged)) {
                notes.add("Discarded the update staged for " + fileName + ".");
            }
        } catch (IOException | SecurityException e) {
            notes.add("Could not discard the update staged at " + staged + " (" + e.getMessage()
                    + "); delete it, or it is swapped in on the next restart.");
        }
    }

    /**
     * Writes the marker that has the platform layer delete a jar.
     *
     * @param fileName The jar's file name.
     * @param notes    Where a failure is noted.
     * @return True when the marker is written.
     */
    private boolean mark(String fileName, List<String> notes) {
        try {
            Files.createDirectories(this.uninstallDirectory);
            Files.writeString(this.uninstallDirectory.resolve(fileName), fileName + System.lineSeparator());
            return true;
        } catch (IOException | SecurityException e) {
            notes.add("Delete " + this.pluginsDirectory.resolve(fileName) + " yourself while the server is stopped ("
                    + e.getMessage() + ").");
            return false;
        }
    }
}
