package io.github.mcseere.mcpackage.tools.spigotmc;

import io.github.mcseere.mcpackage.api.model.PlatformType;
import io.github.mcseere.mcpackage.tools.AbstractDependencyTool;
import io.github.mcseere.mcpackage.tools.PackageToolPort;
import io.github.mcseere.mcpackage.tools.PluginTool;

/**
 * {@code mcpackage_spigotmc_dependency}: resolves a SpigotMC version's dependencies.
 */
public final class SpigotMCDependencyTool extends AbstractDependencyTool implements PluginTool {

    /**
     * Builds the tool.
     *
     * @param port The server side the tool works through.
     */
    public SpigotMCDependencyTool(PackageToolPort port) {
        super(port, PlatformType.SPIGOTMC, "its numeric resource id",
                "the plugin.yml inside the resource's jar, which is downloaded to read it");
    }
}
