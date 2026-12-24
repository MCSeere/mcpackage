package io.github.mcseere.mcpackage.bukkit;

import io.github.mcengine.mclibs.bukkit.agent.AgentServices;
import io.github.mcengine.mclibs.bukkit.scheduler.PlatformScheduler;
import io.github.mcengine.mclibs.bukkit.scheduler.PlatformSchedulers;
import io.github.mcseere.mcpackage.bukkit.report.RunReporter;
import io.github.mcseere.mcpackage.common.MCPackageProvider;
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
import io.github.mcseere.mcpackage.bukkit.tools.BukkitPackageToolPort;
import io.github.mcseere.mcpackage.bukkit.update.UpdateFolderSwap;
import io.github.mcseere.mcpackage.tools.PackageTools;
import org.bukkit.command.PluginCommand;
import org.bukkit.plugin.ServicePriority;
import org.bukkit.plugin.java.JavaPlugin;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * The plugin on every server: it reads the configuration, builds the providers
 * and services, wires {@code /mcpackage} and registers its tools with MCAgents
 * when that runs. What differs between SpigotMC, PaperMC and Folia is behind
 * the scheduler of MCLibs.
 *
 * <p><strong>MCAgents is optional.</strong> Without it the commands work the
 * same and no AI tools are registered.</p>
 */
public final class MCPackagePlugin extends JavaPlugin {

    /**
     * The system property that records the shutdown hook is armed.
     */
    private static final String SWAP_HOOK_PROPERTY = "mcseere.mcpackage.swapHook";

    /**
     * The server's schedulers; null until enabled.
     */
    private PlatformScheduler scheduler;

    /**
     * Everything built from the current configuration; replaced whole on reload.
     */
    private volatile MCPackageRuntime runtime;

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
        UpdateFolderSwap.preload(getFile().toPath());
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

        this.scheduler = PlatformSchedulers.create(this);
        this.runtime = MCPackageRuntime.create(this, this.scheduler, PackageConfig.from(getConfig()));
        MCPackageProvider provider = new MCPackageProvider(() -> this.runtime.services(), ServerPlugins::isInstalled);
        getServer().getServicesManager().register(MCPackageProvider.class, provider, this, ServicePriority.Normal);

        registerCommand(provider);

        // The tools are an extra: without MCAgents the commands keep running.
        AgentServices.find(this).ifPresent(service ->
                service.registerCategory(PackageTools.CATEGORY_ID, PackageTools.CATEGORY_DESCRIPTION));
        AgentServices.register(this, PackageTools.all(provider, new BukkitPackageToolPort(this, this.scheduler)));

        logger.info("MCPackage enabled with " + provider.platforms().size() + " platform(s).");
    }

    /**
     * Rereads {@code config.yml} and rebuilds the runtime.
     *
     * @return True when the new settings are in use, false when the old ones stay.
     */
    private boolean reloadRuntime() {
        try {
            reloadConfig();
            this.runtime = MCPackageRuntime.create(this, this.scheduler, PackageConfig.from(getConfig()));
            return true;
        } catch (RuntimeException e) {
            getLogger().log(Level.SEVERE, "Could not reload config.yml.", e);
            return false;
        }
    }

    /**
     * Wires {@code /mcpackage} and its completer.
     */
    private void registerCommand(MCPackageProvider provider) {
        RunReporter reporter = new RunReporter(this, this.scheduler);
        List<Subcommand> subcommands = new ArrayList<>();
        subcommands.add(new HandleHelp(() -> subcommands));
        subcommands.add(new HandleSearch(provider, reporter, () -> this.runtime.config().searchLimit()));
        subcommands.add(new HandleInstall(provider, reporter));
        subcommands.add(new HandleUninstall(provider, reporter));
        subcommands.add(new HandleUpdate(provider, reporter));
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
        getServer().getServicesManager().unregisterAll(this);
        getLogger().info("MCPackage has been disabled.");
    }
}
