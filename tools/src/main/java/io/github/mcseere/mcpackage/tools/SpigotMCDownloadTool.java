package io.github.mcseere.mcpackage.tools;

import io.github.mcseere.mcpackage.api.model.PlatformType;

/**
 * {@code mcpackage_spigotmc_download}: installs a SpigotMC project's jar into the plugins folder.
 */
public final class SpigotMCDownloadTool extends AbstractDownloadTool implements PluginTool {

    /**
     * Builds the tool.
     *
     * @param port The server side the tool works through.
     */
    public SpigotMCDownloadTool(PackageToolPort port) {
        super(port, PlatformType.SPIGOTMC, "its numeric resource id");
    }
}
