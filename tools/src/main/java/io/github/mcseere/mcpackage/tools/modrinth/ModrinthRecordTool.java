package io.github.mcseere.mcpackage.tools.modrinth;

import io.github.mcseere.mcpackage.api.model.PlatformType;
import io.github.mcseere.mcpackage.tools.AbstractRecordTool;
import io.github.mcseere.mcpackage.tools.PackageToolPort;
import io.github.mcseere.mcpackage.tools.PluginTool;

/**
 * {@code mcpackage_modrinth_record}: records an installed Modrinth jar in the platform's state file.
 */
public final class ModrinthRecordTool extends AbstractRecordTool implements PluginTool {

    /**
     * Builds the tool.
     *
     * @param port The server side the tool works through.
     */
    public ModrinthRecordTool(PackageToolPort port) {
        super(port, PlatformType.MODRINTH, "its slug or id, such as luckperms");
    }
}
