package io.github.mcseere.mcpackage.tools.hangar;

import io.github.mcseere.mcpackage.api.model.PlatformType;
import io.github.mcseere.mcpackage.tools.AbstractDiscoveryTool;
import io.github.mcseere.mcpackage.tools.PackageToolPort;
import io.github.mcseere.mcpackage.tools.PluginTool;

/**
 * {@code mcpackage_hangar_discovery}: searches Hangar for plugins.
 */
public final class HangarDiscoveryTool extends AbstractDiscoveryTool implements PluginTool {

    /**
     * Builds the tool.
     *
     * @param port The server side the tool works through.
     */
    public HangarDiscoveryTool(PackageToolPort port) {
        super(port, PlatformType.HANGAR, "author/slug, such as GeyserMC/Geyser",
                "Words to search Hangar projects for.");
    }
}
