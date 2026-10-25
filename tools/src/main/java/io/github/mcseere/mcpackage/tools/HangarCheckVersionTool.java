package io.github.mcseere.mcpackage.tools;

import io.github.mcseere.mcpackage.api.model.PlatformType;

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
