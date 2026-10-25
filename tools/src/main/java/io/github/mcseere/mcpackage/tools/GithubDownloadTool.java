package io.github.mcseere.mcpackage.tools;

import io.github.mcseere.mcpackage.api.model.PlatformType;

/**
 * {@code mcpackage_github_download}: installs a GitHub project's jar into the plugins folder.
 */
public final class GithubDownloadTool extends AbstractDownloadTool implements PluginTool {

    /**
     * Builds the tool.
     *
     * @param port The server side the tool works through.
     */
    public GithubDownloadTool(PackageToolPort port) {
        super(port, PlatformType.GITHUB, "the repository as owner/repo");
    }
}
