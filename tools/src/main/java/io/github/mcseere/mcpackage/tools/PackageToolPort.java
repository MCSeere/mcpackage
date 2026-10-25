package io.github.mcseere.mcpackage.tools;

import io.github.mcseere.mcpackage.api.IPlatformProvider;
import io.github.mcseere.mcpackage.api.model.InstalledPackage;
import io.github.mcseere.mcpackage.api.model.PlatformType;
import io.github.mcseere.mcpackage.common.report.RunReport;
import io.github.mcseere.mcpackage.common.service.InstallReport;

import java.util.Optional;
import java.util.concurrent.CompletableFuture;

/**
 * What the tools need from the running server, in plain data.
 *
 * <p>The Bukkit side implements this; the tools never see a platform or an
 * MCAgents type. An implementation must not touch a player entity off its
 * owning thread.</p>
 */
public interface PackageToolPort {

    /**
     * Gets an enabled platform's provider.
     *
     * @param platform The platform.
     * @return The provider, or empty when the platform is disabled in config.yml.
     */
    Optional<IPlatformProvider> provider(PlatformType platform);

    /**
     * Decides whether a caller may use a tool guarded by a node.
     *
     * @param caller     Who the call runs for.
     * @param permission The node the tool requires.
     * @return A future completing with true when the caller is the server, or an
     *         online player holding the node.
     */
    CompletableFuture<Boolean> isAllowed(ToolCaller caller, String permission);

    /**
     * Reads what MCPackage has recorded for a project.
     *
     * @param platform  The platform.
     * @param projectId The project.
     * @return The record, or empty when it was not installed by MCPackage.
     */
    Optional<InstalledPackage> installed(PlatformType platform, String projectId);

    /**
     * Reports whether a plugin of a given name is installed on this server.
     *
     * @param pluginName The plugin name, compared ignoring case.
     * @return True when it is.
     */
    boolean isPluginInstalled(String pluginName);

    /**
     * Installs a package into the plugins folder and records it.
     *
     * @param platform   The platform.
     * @param projectId  The project.
     * @param version    The version; null or blank for the newest.
     * @param targetFile The version's file the agent chose, as the version lists it.
     * @return A future completing with the report; it never fails.
     */
    CompletableFuture<InstallReport> install(PlatformType platform, String projectId, String version, String targetFile);

    /**
     * Appends a tool run to today's log.
     *
     * @param caller Who the call ran for.
     * @param report What it did.
     */
    void log(ToolCaller caller, RunReport report);
}
