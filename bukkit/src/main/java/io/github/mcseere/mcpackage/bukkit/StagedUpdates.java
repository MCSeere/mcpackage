package io.github.mcseere.mcpackage.bukkit;

import io.github.mcseere.mcpackage.bukkit.update.UpdateFolderSwap;
import org.bukkit.plugin.java.JavaPlugin;

import java.io.File;
import java.nio.file.Path;
import java.util.logging.Logger;

/**
 * Puts staged updates and uninstalls in place before the server loads the other plugins,
 * and once more when the JVM exits.
 */
final class StagedUpdates {

    /**
     * The system property that records the shutdown hook is armed.
     */
    private static final String SWAP_HOOK_PROPERTY = "mcseere.mcpackage.swapHook";

    private StagedUpdates() {
    }

    /**
     * Deletes the jars marked in {@code plugins/MCLibs/mcpackage/uninstall/}, applies
     * the updates staged in {@code plugins/MCLibs/mcpackage/update/}, and arms the
     * shutdown hook that does both for what is marked or staged while the
     * server runs.
     *
     * <p>Bukkit no longer swaps MCPackage's updates, because they are not in its
     * own {@code plugins/update/}; see {@link UpdateFolderSwap} for why the swap
     * runs both here and when the JVM exits.</p>
     *
     * @param plugin MCPackage, while the server loads it.
     * @param jar    The jar of MCPackage.
     */
    static void apply(JavaPlugin plugin, File jar) {
        Path plugins = plugin.getDataFolder().toPath().getParent();
        Path jars = MCPackageRuntime.jarFolder(plugins);
        Path updateFolder = jars.resolve(MCPackageRuntime.UPDATE_FOLDER);
        Path uninstallFolder = jars.resolve(MCPackageRuntime.UNINSTALL_FOLDER);
        Logger logger = plugin.getLogger();
        UpdateFolderSwap.preload(jar.toPath());
        UpdateFolderSwap.removeUninstalled(uninstallFolder, plugins, logger);
        UpdateFolderSwap.apply(updateFolder, plugins, logger);
        // One hook per JVM, even across /reload, where this class is loaded again.
        if (System.getProperty(SWAP_HOOK_PROPERTY) == null) {
            System.setProperty(SWAP_HOOK_PROPERTY, "armed");
            Runtime.getRuntime().addShutdownHook(new Thread(new SwapOnExit(updateFolder, uninstallFolder, plugins, logger),
                    "MCPackage update swap"));
        }
    }

    /**
     * Applies the staged updates when the JVM exits, after the server has
     * disabled its plugins and released their jars.
     *
     * @param updateFolder    MCPackage's update folder.
     * @param uninstallFolder MCPackage's folder of jars to delete.
     * @param plugins         The server's plugins folder.
     * @param logger          Where the swap is logged.
     */
    private record SwapOnExit(Path updateFolder, Path uninstallFolder, Path plugins, Logger logger) implements Runnable {

        @Override
        public void run() {
            try {
                UpdateFolderSwap.removeUninstalled(this.uninstallFolder, this.plugins, this.logger);
                UpdateFolderSwap.apply(this.updateFolder, this.plugins, this.logger);
            } catch (Throwable t) {
                // The JVM is exiting: report, never throw.
                System.err.println("[MCPackage] Could not apply the staged updates and uninstalls: " + t);
            }
        }
    }
}
