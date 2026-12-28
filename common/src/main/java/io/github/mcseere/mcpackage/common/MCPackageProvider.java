package io.github.mcseere.mcpackage.common;

import io.github.mcseere.mcpackage.api.model.InstalledPackage;
import io.github.mcseere.mcpackage.api.model.PackageDependency;
import io.github.mcseere.mcpackage.api.model.PackageInfo;
import io.github.mcseere.mcpackage.api.model.PackageVersion;
import io.github.mcseere.mcpackage.api.model.PlatformType;
import io.github.mcseere.mcpackage.api.model.PluginNote;
import io.github.mcseere.mcpackage.common.service.InstallReport;
import io.github.mcseere.mcpackage.common.service.PackageServices;
import io.github.mcseere.mcpackage.common.service.SearchReport;
import io.github.mcseere.mcpackage.common.service.UninstallReport;
import io.github.mcseere.mcpackage.common.service.UpdateReport;

import java.util.Collection;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.CompletableFuture;
import java.util.function.Predicate;
import java.util.function.Supplier;

/**
 * The API of MCPackage, for its own commands and AI tools and for other plugins.
 * Get it with {@code Bukkit.getServicesManager().load(MCPackageProvider.class)};
 * it is registered only while MCPackage is enabled, and stays valid across
 * {@code /package reload}.
 *
 * <p><strong>No function checks a permission.</strong> Installing, uninstalling,
 * updating and recording change what the server runs, so a plugin that calls
 * them for a player must check that player itself.</p>
 *
 * <p>Every function may be called on any thread, including a game or region
 * thread. A future completes on a background thread, so go back through the
 * server's scheduler before touching a player or a world. Arguments are never
 * {@code null} unless a function says so.</p>
 */
public final class MCPackageProvider {

    private final Supplier<PackageServices> services;
    private final Predicate<String> pluginInstalled;

    /**
     * Built by MCPackage; other plugins load it from the services manager.
     *
     * @param services        The services in use now.
     * @param pluginInstalled Tells whether the server has a plugin with a name.
     */
    public MCPackageProvider(Supplier<PackageServices> services, Predicate<String> pluginInstalled) {
        this.services = Objects.requireNonNull(services, "services");
        this.pluginInstalled = Objects.requireNonNull(pluginInstalled, "pluginInstalled");
    }

    /**
     * Gets the platforms switched on in the settings. Reads memory.
     *
     * @return The platforms; cannot be changed.
     */
    public Set<PlatformType> platforms() {
        return this.services.get().platforms().platforms();
    }

    /**
     * Searches several platforms at once.
     *
     * @param query     What to search for; on SpigotMC, the numeric author id.
     * @param limit     The most results per platform.
     * @param platforms The platforms to ask.
     * @return A future with the report. A platform that is off or fails is listed in
     *         {@link SearchReport#errors()}, and the future still completes normally.
     */
    public CompletableFuture<SearchReport> search(String query, int limit, Collection<PlatformType> platforms) {
        return this.services.get().search().search(query, limit, platforms);
    }

    /**
     * Searches one platform.
     *
     * @param platform The platform.
     * @param query    What to search for; on SpigotMC, the numeric author id.
     * @param limit    The most results.
     * @return A future with the matches, best first. It fails with a {@code ProviderException}
     *         when the platform is off or the request fails.
     */
    public CompletableFuture<List<PackageInfo>> searchPlatform(PlatformType platform, String query, int limit) {
        return this.services.get().platforms().search(platform, query, limit);
    }

    /**
     * Gets the newest version of a project.
     *
     * @param platform  The platform.
     * @param projectId The project, as the platform identifies it.
     * @return A future with the version. It fails with a {@code ProviderException} when the platform
     *         is off, the project has no version or the request fails.
     */
    public CompletableFuture<PackageVersion> latestVersion(PlatformType platform, String projectId) {
        return this.services.get().platforms().latestVersion(platform, projectId);
    }

    /**
     * Gets one named version of a project.
     *
     * @param platform  The platform.
     * @param projectId The project, as the platform identifies it.
     * @param version   The version or tag.
     * @return A future with the version. It fails with a {@code ProviderException} when the platform
     *         is off, there is no such version or the request fails.
     */
    public CompletableFuture<PackageVersion> version(PlatformType platform, String projectId, String version) {
        return this.services.get().platforms().version(platform, projectId, version);
    }

    /**
     * Gets the plugins a version depends on.
     *
     * @param platform  The platform.
     * @param projectId The project, as the platform identifies it.
     * @param version   The version or tag; {@code null} or blank for the newest.
     * @return A future with the dependencies, empty when none are published. It fails with a
     *         {@code ProviderException} when the platform is off or the request fails.
     */
    public CompletableFuture<List<PackageDependency>> dependencies(PlatformType platform, String projectId,
                                                                   String version) {
        return this.services.get().platforms().dependencies(platform, projectId, version);
    }

    /**
     * Downloads a plugin into the plugins folder; it loads on the next restart. A project that is
     * already recorded, or a plugin that is already installed, is skipped. Checks no permission.
     *
     * @param platform   The platform.
     * @param projectId  The project, as the platform identifies it.
     * @param version    The version or tag; {@code null} or blank for the newest.
     * @param targetFile The jar to take, as the version lists it; {@code null} or blank takes the only
     *                   jar, or lets the configured AI choose between several.
     * @param record     True to record the install, so updates and uninstall know it.
     * @return A future with the report. Failures are reported in it, with
     *         {@link InstallReport#success()} false; a skipped install has {@code skipped} true.
     */
    public CompletableFuture<InstallReport> install(PlatformType platform, String projectId, String version,
                                                    String targetFile, boolean record) {
        return this.services.get().log().installed(platform, projectId, this.services.get().install()
                .install(platform, projectId, version, targetFile, record, this.pluginInstalled));
    }

    /**
     * Removes a recorded plugin: its record now, its jar when the server stops. Checks no permission.
     *
     * @param platform  The platform it was installed from.
     * @param projectId The project, compared ignoring case.
     * @return A future with the report. A project that is not recorded, or records that cannot be read,
     *         give {@link UninstallReport#success()} false.
     */
    public CompletableFuture<UninstallReport> uninstall(PlatformType platform, String projectId) {
        return this.services.get().log().uninstalled(platform, projectId,
                this.services.get().uninstall().uninstall(platform, projectId));
    }

    /**
     * Compares every recorded plugin with its platform, and downloads the newer ones to apply on the
     * next restart when asked. A check may still correct a record whose jar was replaced by hand.
     * Checks no permission.
     *
     * @param apply True to download the updates, false to only check.
     * @return A future with one entry per record. A run that cannot start says why in
     *         {@link UpdateReport#error()}.
     */
    public CompletableFuture<UpdateReport> update(boolean apply) {
        return this.services.get().log().updated(this.services.get().update().update(apply));
    }

    /**
     * Gets every plugin MCPackage recorded as installed.
     *
     * @return A future with the records. It fails with {@link IllegalStateException} when they cannot
     *         be read.
     */
    public CompletableFuture<List<InstalledPackage>> installedPackages() {
        return this.services.get().records().all();
    }

    /**
     * Finds the record of one project.
     *
     * @param platform  The platform.
     * @param projectId The project, compared ignoring case.
     * @return A future with the record, empty when the project is not recorded. It fails with
     *         {@link IllegalStateException} when the records cannot be read.
     */
    public CompletableFuture<Optional<InstalledPackage>> installedPackage(PlatformType platform, String projectId) {
        return this.services.get().records().find(platform, projectId);
    }

    /**
     * Gets one platform's records without waiting, for uses such as tab completion. It may read
     * small files, never the network.
     *
     * @param platform The platform.
     * @return The records; empty when they cannot be read.
     */
    public List<InstalledPackage> localPackages(PlatformType platform) {
        return this.services.get().records().local(platform);
    }

    /**
     * Records a jar that is already in the plugins folder, so updates and uninstall know it. An earlier
     * record of the same project is replaced. Checks no permission.
     *
     * @param record The record; its file name is a jar directly in the plugins folder.
     * @return A future that completes when the record is written. It fails with a
     *         {@code ProviderException} when there is no such jar or the record cannot be written.
     */
    public CompletableFuture<Void> recordPackage(InstalledPackage record) {
        return this.services.get().log().recorded(record, this.services.get().records().record(record));
    }

    /**
     * Saves which version of each plugin this server runs, one text file per plugin. What a note leaves out, such as
     * the project, is taken from the earlier note or from what another server found. Checks no permission.
     *
     * @param plugins The plugins, each with a name and a version; see {@link PluginNote#of}.
     * @return A future with the notes as saved. One that is not {@link PluginNote#isComplete()} is not updated yet. It
     *         fails with a {@code ProviderException} when a name or a version is missing.
     */
    public CompletableFuture<List<PluginNote>> saveVersions(List<PluginNote> plugins) {
        return this.services.get().log().saved(this.services.get().notes().save(plugins));
    }
}
