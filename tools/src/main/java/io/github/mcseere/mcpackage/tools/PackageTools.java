package io.github.mcseere.mcpackage.tools;

import java.util.List;

/**
 * The set of tools MCPackage registers, and the category they share.
 */
public final class PackageTools {

    /**
     * The category every tool here belongs to.
     */
    public static final String CATEGORY_ID = "mcpackage";

    /**
     * The category's description, which the AI picks the category by.
     */
    public static final String CATEGORY_DESCRIPTION =
            "Tools for managing this server's plugins with MCPackage: discover plugins, check their versions, resolve "
                    + "their dependencies and download them, on GitHub, GitLab, Modrinth, Hangar and SpigotMC.";

    /**
     * Prevents instantiation: this class is a holder of a static factory.
     */
    private PackageTools() {
    }

    /**
     * Builds every tool, backed by one server side port.
     *
     * @param port The server side the tools work through.
     * @return The twenty tools, platform by platform, in registration order.
     */
    public static List<PluginTool> all(PackageToolPort port) {
        return List.of(
                new GithubDiscoveryTool(port), new GithubCheckVersionTool(port),
                new GithubDependencyTool(port), new GithubDownloadTool(port),
                new GitlabDiscoveryTool(port), new GitlabCheckVersionTool(port),
                new GitlabDependencyTool(port), new GitlabDownloadTool(port),
                new ModrinthDiscoveryTool(port), new ModrinthCheckVersionTool(port),
                new ModrinthDependencyTool(port), new ModrinthDownloadTool(port),
                new HangarDiscoveryTool(port), new HangarCheckVersionTool(port),
                new HangarDependencyTool(port), new HangarDownloadTool(port),
                new SpigotMCDiscoveryTool(port), new SpigotMCCheckVersionTool(port),
                new SpigotMCDependencyTool(port), new SpigotMCDownloadTool(port));
    }
}
