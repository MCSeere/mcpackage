package io.github.mcseere.mcpackage.tools.spigotmc;

import io.github.mcseere.mcpackage.api.model.PlatformType;
import io.github.mcseere.mcpackage.tools.AbstractRecordTool;
import io.github.mcseere.mcpackage.tools.PackageToolPort;
import io.github.mcseere.mcpackage.tools.PluginTool;

/**
 * {@code mcpackage_spigotmc_record}: records an installed SpigotMC jar in the platform's state file.
 */
public final class SpigotMCRecordTool extends AbstractRecordTool implements PluginTool {

    /**
     * Builds the tool.
     *
     * @param port The server side the tool works through.
     */
    public SpigotMCRecordTool(PackageToolPort port) {
        super(port, PlatformType.SPIGOTMC, "its numeric resource id");
    }
}
