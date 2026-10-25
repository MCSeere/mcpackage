package io.github.mcseere.mcpackage.tools.hangar;

import io.github.mcseere.mcpackage.api.model.PlatformType;
import io.github.mcseere.mcpackage.tools.AbstractCheckVersionTool;
import io.github.mcseere.mcpackage.tools.PackageToolPort;
import io.github.mcseere.mcpackage.tools.PluginTool;

/**
 * {@code mcpackage_hangar_check_version}: checks a Hangar project's newest or named version.
 */
public final class HangarCheckVersionTool extends AbstractCheckVersionTool implements PluginTool {

    /**
     * Builds the tool.
     *
     * @param port The server side the tool works through.
     */
    public HangarCheckVersionTool(PackageToolPort port) {
        super(port, PlatformType.HANGAR, "author/slug, such as GeyserMC/Geyser");
    }
}
