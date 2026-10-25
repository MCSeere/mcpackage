package io.github.mcseere.mcpackage.tools.gitlab;

import io.github.mcseere.mcpackage.api.model.PlatformType;
import io.github.mcseere.mcpackage.tools.AbstractDiscoveryTool;
import io.github.mcseere.mcpackage.tools.PackageToolPort;
import io.github.mcseere.mcpackage.tools.PluginTool;

/**
 * {@code mcpackage_gitlab_discovery}: searches GitLab for plugins.
 */
public final class GitlabDiscoveryTool extends AbstractDiscoveryTool implements PluginTool {

    /**
     * Builds the tool.
     *
     * @param port The server side the tool works through.
     */
    public GitlabDiscoveryTool(PackageToolPort port) {
        super(port, PlatformType.GITLAB, "its numeric id or group/project path",
                "Words to search GitLab projects for.");
    }
}
