package io.github.mcseere.mcpackage.tools.gitlab;

import io.github.mcseere.mcpackage.api.model.PlatformType;
import io.github.mcseere.mcpackage.tools.AbstractRecordTool;
import io.github.mcseere.mcpackage.tools.PackageToolPort;
import io.github.mcseere.mcpackage.tools.PluginTool;

/**
 * {@code mcpackage_gitlab_record}: records an installed GitLab jar in the platform's state file.
 */
public final class GitlabRecordTool extends AbstractRecordTool implements PluginTool {

    /**
     * Builds the tool.
     *
     * @param port The server side the tool works through.
     */
    public GitlabRecordTool(PackageToolPort port) {
        super(port, PlatformType.GITLAB, "its numeric id or group/project path");
    }
}
