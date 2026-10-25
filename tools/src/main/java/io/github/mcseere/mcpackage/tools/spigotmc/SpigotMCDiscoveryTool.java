package io.github.mcseere.mcpackage.tools.spigotmc;

import io.github.mcseere.mcpackage.api.model.PlatformType;
import io.github.mcseere.mcpackage.tools.AbstractDiscoveryTool;
import io.github.mcseere.mcpackage.tools.PackageToolPort;
import io.github.mcseere.mcpackage.tools.PluginTool;

/**
 * {@code mcpackage_spigotmc_discovery}: searches SpigotMC for plugins.
 */
public final class SpigotMCDiscoveryTool extends AbstractDiscoveryTool implements PluginTool {

    /**
     * Builds the tool.
     *
     * @param port The server side the tool works through.
     */
    public SpigotMCDiscoveryTool(PackageToolPort port) {
        super(port, PlatformType.SPIGOTMC, "its numeric resource id",
                "The numeric SpigotMC author id whose resources to list; SpigotMC offers no free-text search.");
    }
}
