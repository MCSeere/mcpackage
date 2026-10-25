package io.github.mcseere.mcpackage.tools.github;

import io.github.mcseere.mcpackage.api.model.PlatformType;
import io.github.mcseere.mcpackage.tools.AbstractRecordTool;
import io.github.mcseere.mcpackage.tools.PackageToolPort;
import io.github.mcseere.mcpackage.tools.PluginTool;

/**
 * {@code mcpackage_github_record}: records an installed GitHub jar in the platform's state file.
 */
public final class GithubRecordTool extends AbstractRecordTool implements PluginTool {

    /**
     * Builds the tool.
     *
     * @param port The server side the tool works through.
     */
    public GithubRecordTool(PackageToolPort port) {
        super(port, PlatformType.GITHUB, "the repository as owner/repo");
    }
}
