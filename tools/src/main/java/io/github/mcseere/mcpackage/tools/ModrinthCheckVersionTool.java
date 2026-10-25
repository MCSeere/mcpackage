package io.github.mcseere.mcpackage.tools;

import io.github.mcseere.mcpackage.api.model.PlatformType;

/**
 * {@code mcpackage_modrinth_check_version}: checks a Modrinth project's newest or named version.
 */
public final class ModrinthCheckVersionTool extends AbstractCheckVersionTool implements PluginTool {

    /**
     * Builds the tool.
     *
     * @param port The server side the tool works through.
     */
    public ModrinthCheckVersionTool(PackageToolPort port) {
        super(port, PlatformType.MODRINTH, "its slug or id, such as luckperms");
    }
}
