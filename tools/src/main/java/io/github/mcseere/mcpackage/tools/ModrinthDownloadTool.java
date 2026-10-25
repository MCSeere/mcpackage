package io.github.mcseere.mcpackage.tools;

import io.github.mcseere.mcpackage.api.model.PlatformType;

/**
 * {@code mcpackage_modrinth_download}: installs a Modrinth project's jar into the plugins folder.
 */
public final class ModrinthDownloadTool extends AbstractDownloadTool implements PluginTool {

    /**
     * Builds the tool.
     *
     * @param port The server side the tool works through.
     */
    public ModrinthDownloadTool(PackageToolPort port) {
        super(port, PlatformType.MODRINTH, "its slug or id, such as luckperms");
    }
}
