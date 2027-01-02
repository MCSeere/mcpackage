package io.github.mcseere.mcpackage.tools;

import io.github.mcengine.mclibs.api.agent.AgentTool;
import io.github.mcseere.mcpackage.common.MCPackageProvider;
import io.github.mcseere.mcpackage.api.model.PlatformType;

import java.util.List;
import java.util.stream.Stream;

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
                    + "their dependencies, download, record, list, update and uninstall them, and save the versions this server runs, on GitHub, GitLab, Modrinth, Hangar and SpigotMC.";

    /**
     * What the AI is told about each platform, in registration order.
     */
    private static final List<Hints> PLATFORMS = List.of(
            new Hints(PlatformType.GITHUB, "the repository as owner/repo",
                    "Words to search GitHub repositories tagged minecraft-plugin for.",
                    "the repository's plugin.yml or paper-plugin.yml at that release, then the release jar, then the README"),
            new Hints(PlatformType.GITLAB, "its numeric id or group/project path",
                    "Words to search GitLab projects for.",
                    "the repository's plugin.yml or paper-plugin.yml at that release, then the release jar, then the README"),
            new Hints(PlatformType.MODRINTH, "its slug or id, such as luckperms",
                    "Words to search Modrinth plugins for.",
                    "the version's own Modrinth dependency list"),
            new Hints(PlatformType.HANGAR, "author/slug, such as GeyserMC/Geyser",
                    "Words to search Hangar projects for.",
                    "the version's Paper plugin dependencies on Hangar"),
            new Hints(PlatformType.SPIGOTMC, "its numeric resource id",
                    "The numeric SpigotMC author id whose resources to list; SpigotMC offers no free-text search.",
                    "the plugin.yml inside the resource's jar, which is downloaded to read it"));

    /**
     * What differs between the tools of two platforms.
     *
     * @param platform         The platform.
     * @param project          How the platform addresses a project.
     * @param query            What a search query means there.
     * @param dependencySource Where its dependencies are read from.
     */
    private record Hints(PlatformType platform, String project, String query, String dependencySource) {
    }

    /**
     * Prevents instantiation: this class is a holder of a static factory.
     */
    private PackageTools() {
    }

    /**
     * Builds every tool, backed by one server side port.
     *
     * @param packages MCPackage's API.
     * @param port The server side the tools work through.
     * @return The tools, platform by platform, in registration order.
     */
    public static List<AgentTool> all(MCPackageProvider packages, PackageToolPort port) {
        return Stream.concat(PLATFORMS.stream().flatMap(hints -> Stream.<AgentTool>of(
                new DiscoveryTool(packages, port, hints.platform(), hints.project(), hints.query()),
                new CheckVersionTool(packages, port, hints.platform(), hints.project()),
                new DependencyTool(packages, port, hints.platform(), hints.project(), hints.dependencySource()),
                new DownloadTool(packages, port, hints.platform(), hints.project()),
                new RecordTool(packages, port, hints.platform(), hints.project()))),
                Stream.of(new SaveVersionsTool(packages, port), new ListInstalledTool(packages, port),
                        new UninstallTool(packages, port), new CheckUpdatesTool(packages, port),
                        new UpdateTool(packages, port))).toList();
    }
}
