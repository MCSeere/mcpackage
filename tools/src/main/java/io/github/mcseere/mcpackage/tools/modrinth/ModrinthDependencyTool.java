package io.github.mcseere.mcpackage.tools.modrinth;

import io.github.mcseere.mcpackage.api.model.PlatformType;
import io.github.mcseere.mcpackage.tools.AbstractDependencyTool;
import io.github.mcseere.mcpackage.tools.PackageToolPort;
import io.github.mcseere.mcpackage.tools.PluginTool;

/**
 * {@code mcpackage_modrinth_dependency}: resolves a Modrinth version's dependencies.
 */
public final class ModrinthDependencyTool extends AbstractDependencyTool implements PluginTool {

    /**
     * Builds the tool.
     *
     * @param port The server side the tool works through.
     */
    public ModrinthDependencyTool(PackageToolPort port) {
        super(port, PlatformType.MODRINTH, "its slug or id, such as luckperms",
                "the version's own Modrinth dependency list");
    }
}
