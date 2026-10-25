package io.github.mcseere.mcpackage.tools.hangar;

import io.github.mcseere.mcpackage.api.model.PlatformType;
import io.github.mcseere.mcpackage.tools.AbstractDownloadTool;
import io.github.mcseere.mcpackage.tools.PackageToolPort;
import io.github.mcseere.mcpackage.tools.PluginTool;

/**
 * {@code mcpackage_hangar_download}: installs a Hangar project's jar into the plugins folder.
 */
public final class HangarDownloadTool extends AbstractDownloadTool implements PluginTool {

    /**
     * Builds the tool.
     *
     * @param port The server side the tool works through.
     */
    public HangarDownloadTool(PackageToolPort port) {
        super(port, PlatformType.HANGAR, "author/slug, such as GeyserMC/Geyser");
    }
}
