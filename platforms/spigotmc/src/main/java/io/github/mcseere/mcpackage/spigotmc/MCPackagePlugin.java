package io.github.mcseere.mcpackage.spigotmc;

import io.github.mcseere.mcpackage.bukkit.AbstractMCPackagePlugin;
import io.github.mcseere.mcpackage.bukkit.platform.PlatformSupport;

/**
 * SpigotMC entry point.
 *
 * <p>Installs SpigotMC support and inherits the whole lifecycle from
 * {@link AbstractMCPackagePlugin}.</p>
 */
public class MCPackagePlugin extends AbstractMCPackagePlugin {

    /** {@inheritDoc} */
    @Override
    protected PlatformSupport createPlatformSupport() {
        return new SpigotPlatformSupport();
    }
}
