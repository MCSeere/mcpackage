package io.github.mcseere.mcpackage.common.service;

import io.github.mcseere.mcpackage.api.IPlatformProvider;
import io.github.mcseere.mcpackage.api.model.DependencyKind;
import io.github.mcseere.mcpackage.api.model.DownloadResult;
import io.github.mcseere.mcpackage.api.model.InstalledPackage;
import io.github.mcseere.mcpackage.api.model.PackageDependency;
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
 * records it, and checks its dependencies.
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
     * @param platform        The platform.
     * @param projectId       The project.
     * @param version         The version or tag; null or blank for the newest.
     * @param pluginInstalled Tells whether a plugin of a given name is on this server.
     * @return A future completing with the report; it never fails.
     */
    public CompletableFuture<InstallReport> install(PlatformType platform, String projectId, String version,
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
        return provider.get().download(projectId, version, this.stagingDirectory, null)
                .thenCompose(download -> place(provider.get(), download, pluginInstalled))
                .exceptionally(failure -> InstallReport.failed(platform, projectId, Failures.message(failure)));
    }

    /**
     * Moves a staged download into place, records it and checks its dependencies.
     *
     * @param provider        The provider it came from.
     * @param download        The staged download.
     * @param pluginInstalled Tells whether a plugin of a given name is on this server.
     * @return A future completing with the report.
     */
    private CompletableFuture<InstallReport> place(IPlatformProvider provider, DownloadResult download,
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
        this.store.record(new InstalledPackage(download.platform(), download.projectId(), download.versionId(),
                download.version(), fileName, Instant.now(this.clock).toString()));
        String message = "installed " + download.version() + " as " + fileName + "; it loads on the next restart.";
        return provider.dependencies(download.projectId(), download.versionId())
                .thenApply(dependencies -> {
                    List<String> missing = dependencies.stream()
                            .filter(d -> d.kind() == DependencyKind.REQUIRED && !pluginInstalled.test(d.name()))
                            .map(PackageDependency::name)
                            .toList();
                    return new InstallReport(download.platform(), download.projectId(), true, message, dependencies, missing, "");
                })
                .exceptionally(failure -> new InstallReport(download.platform(), download.projectId(), true, message,
                        List.of(), List.of(), "Dependencies could not be read: " + Failures.message(failure)));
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
