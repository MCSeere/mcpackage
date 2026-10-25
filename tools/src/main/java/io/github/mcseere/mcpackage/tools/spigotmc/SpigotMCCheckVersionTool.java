package io.github.mcseere.mcpackage.tools.spigotmc;

import io.github.mcseere.mcpackage.api.model.PlatformType;
import io.github.mcseere.mcpackage.tools.AbstractCheckVersionTool;
import io.github.mcseere.mcpackage.tools.PackageToolPort;
import io.github.mcseere.mcpackage.tools.PluginTool;

/**
 * {@code mcpackage_spigotmc_check_version}: checks a SpigotMC project's newest or named version.
 */
public final class SpigotMCCheckVersionTool extends AbstractCheckVersionTool implements PluginTool {

    /**
     * Builds the tool.
     *
     * @param port The server side the tool works through.
     */
    public SpigotMCCheckVersionTool(PackageToolPort port) {
        super(port, PlatformType.SPIGOTMC, "its numeric resource id");
    }
}
