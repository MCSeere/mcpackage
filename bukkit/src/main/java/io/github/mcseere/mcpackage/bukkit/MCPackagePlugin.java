package io.github.mcseere.mcpackage.bukkit;

import org.bukkit.plugin.java.JavaPlugin;

/**
 * The class the server loads. It only hands the server's calls to {@link MCPackageLifecycle};
 * the API of the plugin is {@code MCPackageProvider}.
 */
public final class MCPackagePlugin extends JavaPlugin {

    private MCPackageLifecycle lifecycle;

    /** Staged jars must be in place before the server loads the other plugins, so this cannot wait. */
    @Override
    public void onLoad() {
        StagedUpdates.apply(this, getFile());
    }

    @Override
    public void onEnable() {
        lifecycle = new MCPackageLifecycle(this);
        lifecycle.start();
    }

    @Override
    public void onDisable() {
        lifecycle.stop();
    }
}
