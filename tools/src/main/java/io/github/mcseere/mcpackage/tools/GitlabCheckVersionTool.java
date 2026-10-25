package io.github.mcseere.mcpackage.tools;

import io.github.mcseere.mcpackage.api.model.PlatformType;

/**
 * {@code mcpackage_gitlab_check_version}: checks a GitLab project's newest or named version.
 */
public final class GitlabCheckVersionTool extends AbstractCheckVersionTool implements PluginTool {

    /**
     * Builds the tool.
     *
     * @param port The server side the tool works through.
     */
    public GitlabCheckVersionTool(PackageToolPort port) {
        super(port, PlatformType.GITLAB, "its numeric id or group/project path");
    }
}
