package io.github.mcseere.mcpackage.foliamc;

import io.github.mcseere.mcpackage.bukkit.AbstractMCPackagePlugin;
import io.github.mcseere.mcpackage.bukkit.platform.PlatformSupport;

/**
 * FoliaMC entry point.
 *
 * <p>Installs FoliaMC support and inherits the whole lifecycle from
 * {@link AbstractMCPackagePlugin}.</p>
 */
public class MCPackagePlugin extends AbstractMCPackagePlugin {

    /** {@inheritDoc} */
    @Override
    protected PlatformSupport createPlatformSupport() {
        return new FoliaPlatformSupport();
    }
}
