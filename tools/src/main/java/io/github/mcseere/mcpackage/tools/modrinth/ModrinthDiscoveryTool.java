package io.github.mcseere.mcpackage.tools.modrinth;

import io.github.mcseere.mcpackage.api.model.PlatformType;
import io.github.mcseere.mcpackage.tools.AbstractDiscoveryTool;
import io.github.mcseere.mcpackage.tools.PackageToolPort;
import io.github.mcseere.mcpackage.tools.PluginTool;

/**
 * {@code mcpackage_modrinth_discovery}: searches Modrinth for plugins.
 */
public final class ModrinthDiscoveryTool extends AbstractDiscoveryTool implements PluginTool {

    /**
     * Builds the tool.
     *
     * @param port The server side the tool works through.
     */
    public ModrinthDiscoveryTool(PackageToolPort port) {
        super(port, PlatformType.MODRINTH, "its slug or id, such as luckperms",
                "Words to search Modrinth plugins for.");
    }
}
