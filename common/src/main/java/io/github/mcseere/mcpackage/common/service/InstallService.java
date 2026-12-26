package io.github.mcseere.mcpackage.common.service;

import io.github.mcseere.mcpackage.api.IPlatformProvider;
import io.github.mcseere.mcpackage.api.model.DependencyKind;
import io.github.mcseere.mcpackage.api.model.DownloadResult;
import io.github.mcseere.mcpackage.api.model.InstalledPackage;
import io.github.mcseere.mcpackage.api.model.PackageDependency;
import io.github.mcseere.mcpackage.api.model.PlatformType;
import io.github.mcseere.mcpackage.common.Failures;
import io.github.mcseere.mcpackage.common.ai.FileSelector;
import io.github.mcseere.mcpackage.common.provider.ProviderRegistry;
import io.github.mcseere.mcpackage.common.state.PackageStates;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Clock;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.CompletableFuture;
import java.util.function.Function;
import java.util.function.Predicate;

/**
 * Installs one package: downloads its jar, places it in the plugins folder,
 * records it when asked to, and checks its dependencies.
 *
 * <p>Recording is the caller's choice. {@code /package install} records in the
 * same step; the AI download tool does not, because the agent records the
 * install itself with the record tool, so one install is never written twice
 * by two paths.</p>
 *
 * <p>The jar is downloaded into a staging folder first and only moved into the
 * plugins folder when no file of that name is there, so an install never
 * overwrites a plugin the server is running. Nothing is loaded: the plugin
 * starts on the next restart.</p>
 *
 * <p>The state record is read before anything else: a project already
 * recorded is skipped, since replacing it is what an update does, and costs no
 * platform request and no AI tokens. Only then is the release fetched and,
 * when it has several jars and no file was named, the AI asked which one runs
 * on this server.</p>
 *
 * <p>A project id is only unique on its own platform, so once the download is
 * staged its plugin name is compared with every jar in the plugins folder: a
 * plugin already there — from another platform, or put there by hand — is
 * never installed a second time, see {@link InstalledPlugins}.</p>
 */
public final class InstallService {

    /**
     * The providers in use.
     */
    private final ProviderRegistry registry;

    /**
     * The state files.
     */
    private final PackageStates store;

    /**
     * The server's plugins folder.
     */
    private final Path pluginsDirectory;

    /**
     * Where downloads wait before they are moved into place.
     */
    private final Path stagingDirectory;

    /**
     * Where markers of jars to delete wait for the server to stop.
     */
    private final Path uninstallDirectory;

    /**
     * The clock install times are read from.
     */
    private final Clock clock;

    /**
     * Asks the AI which of a version's jars to take when no file is named.
     */
    private final FileSelector selector;

    /**
     * Builds the service.
     *
     * @param registry           The providers in use.
     * @param store              The state files.
     * @param pluginsDirectory   The server's plugins folder.
     * @param stagingDirectory   Where downloads wait before they are moved into place.
     * @param uninstallDirectory Where markers of jars to delete wait for the server to stop.
     * @param clock              The clock install times are read from.
     * @param selector           Asks the AI which of a version's jars to take when no file is named.
     */
    public InstallService(ProviderRegistry registry, PackageStates store, Path pluginsDirectory,
                          Path stagingDirectory, Path uninstallDirectory, Clock clock, FileSelector selector) {
        this.registry = registry;
        this.store = store;
        this.pluginsDirectory = pluginsDirectory;
        this.stagingDirectory = stagingDirectory;
        this.uninstallDirectory = uninstallDirectory;
        this.clock = clock;
        this.selector = selector;
    }

    /**
     * Installs a package, away from the calling thread, since the records may
     * be kept on the central server.
     *
     * <p>An agent names the file it chose in {@code targetFile}, and exactly
     * that file is fetched. A caller with no agent of its own, such as
     * {@code /package install}, passes null: a single jar is taken as it is,
     * and between several the configured AI chooses, see {@link InstallTarget}.</p>
     *
     * @param platform        The platform.
     * @param projectId       The project.
     * @param version         The version or tag; null or blank for the newest.
     * @param targetFile      The version's file to fetch; null or blank to choose its jar.
     * @param record          True to write the state file record too; false to leave it to the caller.
     * @param pluginInstalled Tells whether a plugin of a given name is on this server.
     * @return A future completing with the report; it never fails.
     */
    public CompletableFuture<InstallReport> install(PlatformType platform, String projectId, String version,
                                                    String targetFile, boolean record,
                                                    Predicate<String> pluginInstalled) {
        return CompletableFuture.supplyAsync(() -> start(platform, projectId, version, targetFile, record, pluginInstalled))
                .thenCompose(Function.identity())
                .exceptionally(failure -> InstallReport.failed(platform, projectId, Failures.message(failure)));
    }

    /**
     * Installs a package, reading its record on the calling thread. The
     * parameters are those of {@link #install}.
     *
     * @return A future completing with the report.
     */
    private CompletableFuture<InstallReport> start(PlatformType platform, String projectId, String version,
                                                   String targetFile, boolean record, Predicate<String> pluginInstalled) {
        // The record is read first, so an installed project costs no request and no AI tokens.
        Optional<InstalledPackage> existing = this.store.find(platform, projectId);
        if (existing.isPresent()) {
            return done(InstallReport.skipped(platform, projectId, "already installed as " + existing.get().fileName()
                    + " (" + existing.get().version() + "); nothing to do. Run /package update to replace it."));
        }
        Optional<IPlatformProvider> provider = this.registry.get(platform);
        if (provider.isEmpty()) {
            return done(InstallReport.failed(platform, projectId, platform.displayName() + " is disabled in the settings."));
        }
        return InstallTarget.choose(provider.get(), projectId, version, targetFile, this.selector)
                .thenCompose(chosen -> provider.get().download(projectId, chosen.version(), chosen.file(),
                                this.stagingDirectory, null)
                        .thenCompose(download -> place(provider.get(), download, chosen.note(), record, pluginInstalled)));
    }

    /**
     * Moves a staged download into place, records it when asked to and checks
     * its dependencies.
     *
     * @param provider        The provider it came from.
     * @param download        The staged download.
     * @param choice          How the file was chosen; empty when the caller named it.
     * @param record          True to write the state file record.
     * @param pluginInstalled Tells whether a plugin of a given name is on this server.
     * @return A future completing with the report.
     */
    private CompletableFuture<InstallReport> place(IPlatformProvider provider, DownloadResult download, String choice,
                                                   boolean record, Predicate<String> pluginInstalled) {
        Optional<String> duplicate = InstalledPlugins.duplicateOf(download.file(), this.pluginsDirectory, this.store);
        if (duplicate.isPresent()) {
            deleteQuietly(download.file());
            return done(InstallReport.skipped(download.platform(), download.projectId(), duplicate.get()
                    + "; MCPackage never installs a plugin twice, so the download was discarded and nothing was recorded."
                    + " To take it from " + download.platform().displayName() + " instead, run /package uninstall first."));
        }
        String fileName = download.file().getFileName().toString();
        Optional<String> refused = PluginsFolder.moveIn(download.file(), this.pluginsDirectory);
        if (refused.isPresent()) {
            return done(InstallReport.failed(download.platform(), download.projectId(), refused.get()));
        }
        InstalledPackage installed = new InstalledPackage(download.platform(), download.projectId(), download.versionId(),
                download.version(), fileName, Instant.now(this.clock).toString());
        if (record) {
            try {
                this.store.record(installed);
            } catch (RuntimeException e) {
                return done(InstallReport.failed(download.platform(), download.projectId(), undo(fileName, e)));
            }
        }
        // An earlier uninstall of this name must not delete the new jar when the server stops.
        deleteQuietly(this.uninstallDirectory.resolve(fileName));
        String message = "installed " + download.version() + " as " + fileName
                + (choice.isEmpty() ? "" : " (" + choice + ")") + DownloadCheck.describe(download) + "; it loads on the next restart"
                + (record ? "." : ". It is not recorded yet, so /package update does not track it until it is.");
        return provider.dependencies(download.projectId(), download.versionId())
                .thenApply(dependencies -> new InstallReport(download.platform(), download.projectId(), true, message,
                        dependencies, missingRequired(dependencies, pluginInstalled), "", installed, record))
                .exceptionally(failure -> new InstallReport(download.platform(), download.projectId(), true, message,
                        List.of(), List.of(), "Dependencies could not be read: " + Failures.message(failure), installed, record));
    }

    /**
     * Takes a jar out of the plugins folder again after its record could not be written.
     *
     * @param fileName The jar's file name.
     * @param failure  Why the record failed.
     * @return What happened, for the report.
     */
    private String undo(String fileName, RuntimeException failure) {
        Path jar = this.pluginsDirectory.resolve(fileName);
        deleteQuietly(jar);
        return "the record could not be written (" + Failures.message(failure) + "), so "
                + (Files.exists(jar) ? fileName + " must be deleted from the plugins folder by hand; it loads on the next restart otherwise."
                : "nothing was installed.");
    }

    /**
     * Names the required dependencies this server lacks.
     *
     * @param dependencies    What the package declares.
     * @param pluginInstalled Tells whether a plugin of a given name is on this server.
     * @return The missing required plugins, in declared order.
     */
    private static List<String> missingRequired(List<PackageDependency> dependencies, Predicate<String> pluginInstalled) {
        return dependencies.stream()
                .filter(d -> d.kind() == DependencyKind.REQUIRED && !pluginInstalled.test(d.name()))
                .map(PackageDependency::name)
                .toList();
    }

    /**
     * Deletes a file, leaving it when it cannot be deleted.
     *
     * @param file The file.
     */
    private static void deleteQuietly(Path file) {
        try {
            Files.deleteIfExists(file);
        } catch (IOException | SecurityException e) {
            // A staged download is replaced by the next one of that name; undo reports a jar that stays.
        }
    }

    /**
     * Wraps a finished report in a future.
     *
     * @param report The report.
     * @return The completed future.
     */
    private static CompletableFuture<InstallReport> done(InstallReport report) {
        return CompletableFuture.completedFuture(report);
    }
}
