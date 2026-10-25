package io.github.mcseere.mcpackage.tools.github;

import io.github.mcseere.mcpackage.api.model.PlatformType;
import io.github.mcseere.mcpackage.tools.AbstractDependencyTool;
import io.github.mcseere.mcpackage.tools.PackageToolPort;
import io.github.mcseere.mcpackage.tools.PluginTool;

/**
 * {@code mcpackage_github_dependency}: resolves a GitHub version's dependencies.
 */
public final class GithubDependencyTool extends AbstractDependencyTool implements PluginTool {

    /**
     * Builds the tool.
     *
     * @param port The server side the tool works through.
     */
    public GithubDependencyTool(PackageToolPort port) {
        super(port, PlatformType.GITHUB, "the repository as owner/repo",
                "the repository's plugin.yml or paper-plugin.yml at that release, then the release jar, then the README");
    }
}
