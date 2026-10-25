package io.github.mcseere.mcpackage.tools;

import io.github.mcseere.mcpackage.api.model.PlatformType;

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
