package io.github.mcseere.mcpackage.bukkit;

import io.github.mcseere.mcpackage.bukkit.bridge.mcagents.MCAgentsBridge;
import io.github.mcseere.mcpackage.bukkit.bridge.mcagents.MCAgentsToolRegistrar;
import io.github.mcseere.mcpackage.bukkit.command.PackageCommand;
import io.github.mcseere.mcpackage.bukkit.command.PackageTabCompleter;
import io.github.mcseere.mcpackage.bukkit.command.sub.HandleHelp;
import io.github.mcseere.mcpackage.bukkit.command.sub.HandleInstall;
import io.github.mcseere.mcpackage.bukkit.command.sub.HandleReload;
import io.github.mcseere.mcpackage.bukkit.command.sub.HandleSearch;
import io.github.mcseere.mcpackage.bukkit.command.sub.HandleUpdate;
import io.github.mcseere.mcpackage.bukkit.command.sub.Subcommand;
import io.github.mcseere.mcpackage.bukkit.config.PackageConfig;
import io.github.mcseere.mcpackage.bukkit.platform.PlatformSupport;
import io.github.mcseere.mcpackage.bukkit.tools.BukkitPackageToolPort;
import io.github.mcseere.mcpackage.tools.PackageTools;
import org.bukkit.command.PluginCommand;
import org.bukkit.plugin.java.JavaPlugin;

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
 * same and the log is written from the plain report.</p>
 */
public abstract class AbstractMCPackagePlugin extends JavaPlugin {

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
     * Boots the plugin.
     */
    @Override
    public void onEnable() {
        Logger logger = getLogger();
        saveDefaultConfig();
        if (!getConfig().getBoolean("enable", true)) {
            logger.warning("Plugin is set to 'enable: false' in config.yml. Shutting down MCPackage...");
            getServer().getPluginManager().disablePlugin(this);
            return;
        }

        this.platformSupport = createPlatformSupport();
        this.bridge = new MCAgentsBridge(logger);
        this.bridge.bind();
        this.runtime = MCPackageRuntime.create(this, this.platformSupport, PackageConfig.from(getConfig()), this.bridge);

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
            this.runtime = MCPackageRuntime.create(this, this.platformSupport, PackageConfig.from(getConfig()), this.bridge);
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
