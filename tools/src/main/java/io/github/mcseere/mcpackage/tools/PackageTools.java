package io.github.mcseere.mcpackage.tools;

import io.github.mcseere.mcpackage.tools.github.GithubCheckVersionTool;
import io.github.mcseere.mcpackage.tools.github.GithubDependencyTool;
import io.github.mcseere.mcpackage.tools.github.GithubDiscoveryTool;
import io.github.mcseere.mcpackage.tools.github.GithubDownloadTool;
import io.github.mcseere.mcpackage.tools.github.GithubRecordTool;
import io.github.mcseere.mcpackage.tools.gitlab.GitlabCheckVersionTool;
import io.github.mcseere.mcpackage.tools.gitlab.GitlabDependencyTool;
import io.github.mcseere.mcpackage.tools.gitlab.GitlabDiscoveryTool;
import io.github.mcseere.mcpackage.tools.gitlab.GitlabDownloadTool;
import io.github.mcseere.mcpackage.tools.gitlab.GitlabRecordTool;
import io.github.mcseere.mcpackage.tools.hangar.HangarCheckVersionTool;
import io.github.mcseere.mcpackage.tools.hangar.HangarDependencyTool;
import io.github.mcseere.mcpackage.tools.hangar.HangarDiscoveryTool;
import io.github.mcseere.mcpackage.tools.hangar.HangarDownloadTool;
import io.github.mcseere.mcpackage.tools.hangar.HangarRecordTool;
import io.github.mcseere.mcpackage.tools.modrinth.ModrinthCheckVersionTool;
import io.github.mcseere.mcpackage.tools.modrinth.ModrinthDependencyTool;
import io.github.mcseere.mcpackage.tools.modrinth.ModrinthDiscoveryTool;
import io.github.mcseere.mcpackage.tools.modrinth.ModrinthDownloadTool;
import io.github.mcseere.mcpackage.tools.modrinth.ModrinthRecordTool;
import io.github.mcseere.mcpackage.tools.spigotmc.SpigotMCCheckVersionTool;
import io.github.mcseere.mcpackage.tools.spigotmc.SpigotMCDependencyTool;
import io.github.mcseere.mcpackage.tools.spigotmc.SpigotMCDiscoveryTool;
import io.github.mcseere.mcpackage.tools.spigotmc.SpigotMCDownloadTool;
import io.github.mcseere.mcpackage.tools.spigotmc.SpigotMCRecordTool;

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
                    + "their dependencies, download them and record them, on GitHub, GitLab, Modrinth, Hangar and SpigotMC.";

    /**
     * Prevents instantiation: this class is a holder of a static factory.
     */
    private PackageTools() {
    }

    /**
     * Builds every tool, backed by one server side port.
     *
     * @param port The server side the tools work through.
     * @return The twenty-five tools, platform by platform, in registration order.
     */
    public static List<PluginTool> all(PackageToolPort port) {
        return List.of(
                new GithubDiscoveryTool(port), new GithubCheckVersionTool(port),
                new GithubDependencyTool(port), new GithubDownloadTool(port),
                new GithubRecordTool(port),
                new GitlabDiscoveryTool(port), new GitlabCheckVersionTool(port),
                new GitlabDependencyTool(port), new GitlabDownloadTool(port),
                new GitlabRecordTool(port),
                new ModrinthDiscoveryTool(port), new ModrinthCheckVersionTool(port),
                new ModrinthDependencyTool(port), new ModrinthDownloadTool(port),
                new ModrinthRecordTool(port),
                new HangarDiscoveryTool(port), new HangarCheckVersionTool(port),
                new HangarDependencyTool(port), new HangarDownloadTool(port),
                new HangarRecordTool(port),
                new SpigotMCDiscoveryTool(port), new SpigotMCCheckVersionTool(port),
                new SpigotMCDependencyTool(port), new SpigotMCDownloadTool(port),
                new SpigotMCRecordTool(port));
    }
}
