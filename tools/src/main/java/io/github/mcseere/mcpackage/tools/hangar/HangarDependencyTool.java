package io.github.mcseere.mcpackage.tools.hangar;

import io.github.mcseere.mcpackage.api.model.PlatformType;
import io.github.mcseere.mcpackage.tools.AbstractDependencyTool;
import io.github.mcseere.mcpackage.tools.PackageToolPort;
import io.github.mcseere.mcpackage.tools.PluginTool;

/**
 * {@code mcpackage_hangar_dependency}: resolves a Hangar version's dependencies.
 */
public final class HangarDependencyTool extends AbstractDependencyTool implements PluginTool {

    /**
     * Builds the tool.
     *
     * @param port The server side the tool works through.
     */
    public HangarDependencyTool(PackageToolPort port) {
        super(port, PlatformType.HANGAR, "author/slug, such as GeyserMC/Geyser",
                "the version's Paper plugin dependencies on Hangar");
    }
}
