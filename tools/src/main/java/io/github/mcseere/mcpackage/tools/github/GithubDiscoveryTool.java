package io.github.mcseere.mcpackage.tools.github;

import io.github.mcseere.mcpackage.api.model.PlatformType;
import io.github.mcseere.mcpackage.tools.AbstractDiscoveryTool;
import io.github.mcseere.mcpackage.tools.PackageToolPort;
import io.github.mcseere.mcpackage.tools.PluginTool;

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
