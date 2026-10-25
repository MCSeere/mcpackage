package io.github.mcseere.mcpackage.tools;

import io.github.mcseere.mcpackage.api.model.PlatformType;

/**
 * {@code mcpackage_gitlab_download}: installs a GitLab project's jar into the plugins folder.
 */
public final class GitlabDownloadTool extends AbstractDownloadTool implements PluginTool {

    /**
     * Builds the tool.
     *
     * @param port The server side the tool works through.
     */
    public GitlabDownloadTool(PackageToolPort port) {
        super(port, PlatformType.GITLAB, "its numeric id or group/project path");
    }
}
