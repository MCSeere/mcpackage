package io.github.mcseere.mcpackage.tools;

import io.github.mcseere.mcpackage.api.model.PlatformType;

/**
 * {@code mcpackage_github_discovery}: searches GitHub for plugins.
 */
public final class GithubDiscoveryTool extends AbstractDiscoveryTool implements PluginTool {

    /**
     * Builds the tool.
     *
     * @param port The server side the tool works through.
     */
    public GithubDiscoveryTool(PackageToolPort port) {
        super(port, PlatformType.GITHUB, "the repository as owner/repo",
                "Words to search GitHub repositories tagged minecraft-plugin for.");
    }
}
