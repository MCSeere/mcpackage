package io.github.mcseere.mcpackage.tools;

import io.github.mcseere.mcpackage.api.model.PlatformType;

/**
 * {@code mcpackage_github_check_version}: checks a GitHub project's newest or named version.
 */
public final class GithubCheckVersionTool extends AbstractCheckVersionTool implements PluginTool {

    /**
     * Builds the tool.
     *
     * @param port The server side the tool works through.
     */
    public GithubCheckVersionTool(PackageToolPort port) {
        super(port, PlatformType.GITHUB, "the repository as owner/repo");
    }
}
