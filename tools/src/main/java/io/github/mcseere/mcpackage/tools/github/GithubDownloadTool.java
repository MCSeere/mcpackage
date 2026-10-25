package io.github.mcseere.mcpackage.tools.github;

import io.github.mcseere.mcpackage.api.model.PlatformType;
import io.github.mcseere.mcpackage.tools.AbstractDownloadTool;
import io.github.mcseere.mcpackage.tools.PackageToolPort;
import io.github.mcseere.mcpackage.tools.PluginTool;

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
