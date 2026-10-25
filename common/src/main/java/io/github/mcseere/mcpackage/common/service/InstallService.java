package io.github.mcseere.mcpackage.common.service;

import io.github.mcseere.mcpackage.api.IPlatformProvider;
import io.github.mcseere.mcpackage.api.ProviderException;
import io.github.mcseere.mcpackage.api.ProviderException.Reason;
import io.github.mcseere.mcpackage.api.model.DependencyKind;
import io.github.mcseere.mcpackage.api.model.DownloadResult;
import io.github.mcseere.mcpackage.api.model.InstalledPackage;
import io.github.mcseere.mcpackage.api.model.PackageDependency;
import io.github.mcseere.mcpackage.api.model.PackageFile;
import io.github.mcseere.mcpackage.api.model.PackageVersion;
import io.github.mcseere.mcpackage.api.model.PlatformType;
import io.github.mcseere.mcpackage.common.Failures;
import io.github.mcseere.mcpackage.common.provider.ProviderRegistry;
import io.github.mcseere.mcpackage.common.state.PackageStateStore;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Clock;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.CompletableFuture;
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
 * starts on the next restart. A project already recorded is refused, since
 * replacing it is what an update does.</p>
 */
public final class InstallService {

    /**
     * The providers in use.
     */
    private final ProviderRegistry registry;

    /**
     * The state files.
     */
    private final PackageStateStore store;

    /**
     * The server's plugins folder.
     */
    private final Path pluginsDirectory;

    /**
     * Where downloads wait before they are moved into place.
     */
    private final Path stagingDirectory;

    /**
     * The clock install times are read from.
     */
    private final Clock clock;

    /**
     * Builds the service.
     *
     * @param registry         The providers in use.
     * @param store            The state files.
     * @param pluginsDirectory The server's plugins folder.
     * @param stagingDirectory Where downloads wait before they are moved into place.
     * @param clock            The clock install times are read from.
     */
    public InstallService(ProviderRegistry registry, PackageStateStore store, Path pluginsDirectory,
                          Path stagingDirectory, Clock clock) {
        this.registry = registry;
        this.store = store;
        this.pluginsDirectory = pluginsDirectory;
        this.stagingDirectory = stagingDirectory;
        this.clock = clock;
    }

    /**
     * Installs a package.
     *
     * <p>An agent names the file it chose in {@code targetFile}, and exactly
     * that file is fetched. A caller with no agent to choose, such as
     * {@code /package install}, passes null and gets the version's jar as
     * {@link PackageVersion#jar()} picks it.</p>
     *
     * @param platform        The platform.
     * @param projectId       The project.
     * @param version         The version or tag; null or blank for the newest.
     * @param targetFile      The version's file to fetch; null or blank for its jar.
     * @param record          True to write the state file record too; false to leave it to the caller.
     * @param pluginInstalled Tells whether a plugin of a given name is on this server.
     * @return A future completing with the report; it never fails.
     */
    public CompletableFuture<InstallReport> install(PlatformType platform, String projectId, String version,
                                                    String targetFile, boolean record,
                                                    Predicate<String> pluginInstalled) {
        Optional<IPlatformProvider> provider = this.registry.get(platform);
        if (provider.isEmpty()) {
            return done(InstallReport.failed(platform, projectId, platform.displayName() + " is disabled in config.yml."));
        }
        Optional<InstalledPackage> existing;
        try {
            existing = this.store.find(platform, projectId);
        } catch (IllegalStateException e) {
            return done(InstallReport.failed(platform, projectId, e.getMessage()));
        }
        if (existing.isPresent()) {
            return done(InstallReport.failed(platform, projectId, "already installed as " + existing.get().fileName()
                    + " (" + existing.get().version() + "); run /package update to replace it."));
        }
        CompletableFuture<Target> target = (targetFile != null && !targetFile.isBlank())
                ? CompletableFuture.completedFuture(new Target(version, targetFile.strip()))
                : defaultJar(provider.get(), projectId, version);
        return target
                .thenCompose(chosen -> provider.get().download(projectId, chosen.version(), chosen.file(),
                        this.stagingDirectory, null))
                .thenCompose(download -> place(provider.get(), download, record, pluginInstalled))
                .exceptionally(failure -> InstallReport.failed(platform, projectId, Failures.message(failure)));
    }

    /**
     * Moves a staged download into place, records it when asked to and checks
     * its dependencies.
     *
     * @param provider        The provider it came from.
     * @param download        The staged download.
     * @param record          True to write the state file record.
     * @param pluginInstalled Tells whether a plugin of a given name is on this server.
     * @return A future completing with the report.
     */
    private CompletableFuture<InstallReport> place(IPlatformProvider provider, DownloadResult download, boolean record,
                                                   Predicate<String> pluginInstalled) {
        String fileName = download.file().getFileName().toString();
        Path target = this.pluginsDirectory.resolve(fileName);
        if (Files.exists(target)) {
            return done(InstallReport.failed(download.platform(), download.projectId(), "a file named " + fileName
                    + " is already in the plugins folder, so the download was left at " + download.file() + "."));
        }
        try {
            Files.createDirectories(this.pluginsDirectory);
            Files.move(download.file(), target);
        } catch (IOException e) {
            return done(InstallReport.failed(download.platform(), download.projectId(),
                    "could not move " + fileName + " into the plugins folder: " + e.getMessage()));
        }
        InstalledPackage installed = new InstalledPackage(download.platform(), download.projectId(), download.versionId(),
                download.version(), fileName, Instant.now(this.clock).toString());
        if (record) {
            this.store.record(installed);
        }
        String message = "installed " + download.version() + " as " + fileName + "; it loads on the next restart"
                + (record ? "." : ". It is not recorded yet, so /package update does not track it until it is.");
        return provider.dependencies(download.projectId(), download.versionId())
                .thenApply(dependencies -> {
                    List<String> missing = dependencies.stream()
                            .filter(d -> d.kind() == DependencyKind.REQUIRED && !pluginInstalled.test(d.name()))
                            .map(PackageDependency::name)
                            .toList();
                    return new InstallReport(download.platform(), download.projectId(), true, message, dependencies, missing,
                            "", installed, record);
                })
                .exceptionally(failure -> new InstallReport(download.platform(), download.projectId(), true, message,
                        List.of(), List.of(), "Dependencies could not be read: " + Failures.message(failure), installed, record));
    }

    /**
     * Gets the server's plugins folder, where installs are placed.
     *
     * @return The folder.
     */
    public Path pluginsDirectory() {
        return this.pluginsDirectory;
    }

    /**
     * Picks a version's jar for a caller that named no file.
     *
     * @param provider  The provider.
     * @param projectId The project.
     * @param version   The version or tag; null or blank for the newest.
     * @return A future completing with the resolved version and the jar's name.
     */
    private static CompletableFuture<Target> defaultJar(IPlatformProvider provider, String projectId, String version) {
        CompletableFuture<PackageVersion> resolved = (version == null || version.isBlank())
                ? provider.latestVersion(projectId) : provider.version(projectId, version.strip());
        return resolved.thenApply(found -> new Target(found.versionId(), found.jar().map(PackageFile::name)
                .orElseThrow(() -> new ProviderException(Reason.NOT_FOUND, provider.platform().displayName() + " "
                        + found.projectId() + " " + found.version() + " has no .jar file."))));
    }

    /**
     * The version and file a download fetches.
     *
     * @param version The version or tag; null or blank for the newest.
     * @param file    The version's file to fetch.
     */
    private record Target(String version, String file) {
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
