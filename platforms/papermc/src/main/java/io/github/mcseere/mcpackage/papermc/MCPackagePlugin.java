package io.github.mcseere.mcpackage.papermc;

import io.github.mcseere.mcpackage.bukkit.AbstractMCPackagePlugin;
import io.github.mcseere.mcpackage.bukkit.platform.PlatformSupport;

/**
 * PaperMC entry point.
 *
 * <p>Installs PaperMC support and inherits the whole lifecycle from
 * {@link AbstractMCPackagePlugin}.</p>
 */
public class MCPackagePlugin extends AbstractMCPackagePlugin {

    /** {@inheritDoc} */
    @Override
    protected PlatformSupport createPlatformSupport() {
        return new PaperPlatformSupport();
    }
}
