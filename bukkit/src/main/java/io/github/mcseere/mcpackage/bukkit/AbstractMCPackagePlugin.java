package io.github.mcseere.mcpackage.bukkit;

import io.github.mcseere.mcpackage.bukkit.bridge.mcagents.MCAgentsBridge;
import io.github.mcseere.mcpackage.bukkit.bridge.mcagents.MCAgentsToolRegistrar;
import io.github.mcseere.mcpackage.bukkit.command.PackageCommand;
import io.github.mcseere.mcpackage.bukkit.command.PackageTabCompleter;
import io.github.mcseere.mcpackage.bukkit.command.sub.HandleHelp;
import io.github.mcseere.mcpackage.bukkit.command.sub.HandleInstall;
import io.github.mcseere.mcpackage.bukkit.command.sub.HandleUninstall;
import io.github.mcseere.mcpackage.bukkit.command.sub.HandleReload;
import io.github.mcseere.mcpackage.bukkit.command.sub.HandleSearch;
import io.github.mcseere.mcpackage.bukkit.command.sub.HandleUpdate;
import io.github.mcseere.mcpackage.bukkit.command.sub.Subcommand;
import io.github.mcseere.mcpackage.bukkit.config.PackageConfig;
import io.github.mcseere.mcpackage.bukkit.platform.PlatformSupport;
import io.github.mcseere.mcpackage.bukkit.tools.BukkitPackageToolPort;
import io.github.mcseere.mcpackage.bukkit.update.UpdateFolderSwap;
import io.github.mcseere.mcpackage.tools.PackageTools;
import org.bukkit.command.PluginCommand;
import org.bukkit.plugin.java.JavaPlugin;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * Shared bootstrap for every platform entry point.
 *
 * <p>The lifecycle is identical on SpigotMC, PaperMC and Folia: read the
 * configuration, install the platform's scheduling support, build the
 * providers and services, bind to MCAgents when it is there, register its tools,
 * and wire {@code /mcpackage}. What differs between platforms is gathered
 * behind {@link PlatformSupport}, so a subclass supplies one object and inherits
 * everything else.</p>
 *
 * <p><strong>MCAgents is optional.</strong> Without it the commands work the
 * same and no AI tools are registered.</p>
 */
public abstract class AbstractMCPackagePlugin extends JavaPlugin {

    /**
     * The system property that records the shutdown hook is armed.
     */
    private static final String SWAP_HOOK_PROPERTY = "mcseere.mcpackage.swapHook";

    /**
     * The platform's scheduling support; null until enabled.
     */
    private PlatformSupport platformSupport;

    /**
     * The binding to MCAgents, bound or not; null until enabled.
     */
    private MCAgentsBridge bridge;

    /**
     * Everything built from the current configuration; replaced whole on reload.
     */
    private volatile MCPackageRuntime runtime;

    /**
     * Constructs the shared bootstrap; Bukkit constructs the plugin itself.
     */
    protected AbstractMCPackagePlugin() {
    }

    /**
     * Supplies the support object for the platform this plugin runs on.
     *
     * @return The platform's support object.
     */
    protected abstract PlatformSupport createPlatformSupport();

    /**
     * Gets everything built from the current configuration.
     *
     * @return The runtime.
     * @throws IllegalStateException When the plugin has not enabled.
     */
    public MCPackageRuntime runtime() {
        MCPackageRuntime current = this.runtime;
        if (current == null) {
            throw new IllegalStateException("MCPackage has not enabled.");
        }
        return current;
    }

    /**
     * Deletes the jars marked in {@code plugins/MCPackage/uninstall/}, applies
     * the updates staged in {@code plugins/MCPackage/update/}, and arms the
     * shutdown hook that does both for what is marked or staged while the
     * server runs.
     *
     * <p>Bukkit no longer swaps MCPackage's updates, because they are not in its
     * own {@code plugins/update/}; see {@link UpdateFolderSwap} for why the swap
     * runs both here and when the JVM exits.</p>
     */
    @Override
    public void onLoad() {
        Path data = getDataFolder().toPath();
        Path updateFolder = data.resolve(MCPackageRuntime.UPDATE_FOLDER);
        Path uninstallFolder = data.resolve(MCPackageRuntime.UNINSTALL_FOLDER);
        Path plugins = data.getParent();
        Logger logger = getLogger();
        UpdateFolderSwap.preload();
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

    /**
     * Boots the plugin.
     */
    @Override
    public void onEnable() {
        Logger logger = getLogger();
        saveDefaultConfig();
        if (!getConfig().getBoolean("enable", false)) {
            logger.warning("Plugin is set to 'enable: false' in config.yml. Shutting down MCPackage...");
            getServer().getPluginManager().disablePlugin(this);
            return;
        }

        this.platformSupport = createPlatformSupport();
        this.bridge = new MCAgentsBridge(logger);
        this.bridge.bind();
        this.runtime = MCPackageRuntime.create(this, this.platformSupport, PackageConfig.from(getConfig()));

        registerCommand();

        // The tools are an extra: without MCAgents the registrar logs once and
        // the commands keep running.
        MCAgentsToolRegistrar.register(this.bridge,
                PackageTools.all(new BukkitPackageToolPort(this, this.platformSupport, this::runtime)), logger);

        logger.info("MCPackage enabled with " + this.runtime.registry().platforms().size() + " platform(s).");
    }

    /**
     * Rereads {@code config.yml} and rebuilds the runtime.
     *
     * @return True when the new settings are in use, false when the old ones stay.
     */
    public boolean reloadRuntime() {
        try {
            reloadConfig();
            this.runtime = MCPackageRuntime.create(this, this.platformSupport, PackageConfig.from(getConfig()));
            return true;
        } catch (RuntimeException e) {
            getLogger().log(Level.SEVERE, "Could not reload config.yml.", e);
            return false;
        }
    }

    /**
     * Wires {@code /mcpackage} and its completer.
     */
    private void registerCommand() {
        List<Subcommand> subcommands = new ArrayList<>();
        subcommands.add(new HandleHelp(() -> subcommands));
        subcommands.add(new HandleSearch(this::runtime));
        subcommands.add(new HandleInstall(this::runtime));
        subcommands.add(new HandleUninstall(this::runtime));
        subcommands.add(new HandleUpdate(this::runtime));
        subcommands.add(new HandleReload(this::reloadRuntime));
        PackageCommand command = new PackageCommand(subcommands);
        PluginCommand registered = getCommand("mcpackage");
        if (registered == null) {
            getLogger().severe("plugin.yml declares no 'mcpackage' command; the command is unavailable.");
            return;
        }
        registered.setExecutor(command);
        registered.setTabCompleter(new PackageTabCompleter(command));
    }

    /**
     * Shuts the plugin down. Runs in flight finish or are dropped with the
     * server; nothing needs saving, since every state write is already on disk.
     */
    @Override
    public void onDisable() {
        getLogger().info("MCPackage has been disabled.");
    }
}
