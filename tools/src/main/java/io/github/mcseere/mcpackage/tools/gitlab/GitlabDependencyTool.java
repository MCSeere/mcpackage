package io.github.mcseere.mcpackage.tools.gitlab;

import io.github.mcseere.mcpackage.api.model.PlatformType;
import io.github.mcseere.mcpackage.tools.AbstractDependencyTool;
import io.github.mcseere.mcpackage.tools.PackageToolPort;
import io.github.mcseere.mcpackage.tools.PluginTool;

/**
 * {@code mcpackage_gitlab_dependency}: resolves a GitLab version's dependencies.
 */
public final class GitlabDependencyTool extends AbstractDependencyTool implements PluginTool {

    /**
     * Builds the tool.
     *
     * @param port The server side the tool works through.
     */
    public GitlabDependencyTool(PackageToolPort port) {
        super(port, PlatformType.GITLAB, "its numeric id or group/project path",
                "the repository's plugin.yml or paper-plugin.yml at that release, then the release jar, then the README");
    }
}
