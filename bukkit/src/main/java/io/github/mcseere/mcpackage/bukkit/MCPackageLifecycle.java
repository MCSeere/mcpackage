package io.github.mcseere.mcpackage.bukkit;

import io.github.mcengine.mclibs.bukkit.agent.AgentCommands;
import io.github.mcengine.mclibs.bukkit.agent.AgentServices;
import io.github.mcengine.mclibs.bukkit.log.PluginLogs;
import io.github.mcengine.mclibs.bukkit.scheduler.PlatformScheduler;
import io.github.mcengine.mclibs.bukkit.scheduler.PlatformSchedulers;
import io.github.mcengine.mclibs.bukkit.settings.PluginSettings;
import io.github.mcengine.mclibs.bukkit.version.PluginVersions;
import io.github.mcseere.mcpackage.api.Permissions;
import io.github.mcseere.mcpackage.bukkit.report.RunReporter;
import io.github.mcseere.mcpackage.common.MCPackageProvider;
import io.github.mcseere.mcpackage.bukkit.command.PackageCommand;
import io.github.mcseere.mcpackage.bukkit.command.PackageTabCompleter;
import io.github.mcseere.mcpackage.bukkit.command.sub.HandleHelp;
import io.github.mcseere.mcpackage.bukkit.command.sub.HandleInstall;
import io.github.mcseere.mcpackage.bukkit.command.sub.HandleList;
import io.github.mcseere.mcpackage.bukkit.command.sub.HandleUninstall;
import io.github.mcseere.mcpackage.bukkit.command.sub.HandleReload;
import io.github.mcseere.mcpackage.bukkit.command.sub.HandleSearch;
import io.github.mcseere.mcpackage.bukkit.command.sub.HandleUpdate;
import io.github.mcseere.mcpackage.bukkit.command.sub.Subcommand;
import io.github.mcseere.mcpackage.bukkit.config.PackageConfig;
import io.github.mcseere.mcpackage.bukkit.tools.BukkitPackageToolPort;
import io.github.mcseere.mcpackage.tools.PackageTools;
import org.bukkit.command.PluginCommand;
import org.bukkit.plugin.ServicePriority;
import org.bukkit.plugin.java.JavaPlugin;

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
final class MCPackageLifecycle {

    private final JavaPlugin plugin;

    /**
     * The server's schedulers; null until enabled.
     */
    private PlatformScheduler scheduler;

    /**
     * Everything built from the current configuration; replaced whole on reload.
     */
    private volatile MCPackageRuntime runtime;

    /**
     * @param plugin The plugin this starts and stops.
     */
    MCPackageLifecycle(JavaPlugin plugin) {
        this.plugin = plugin;
    }

    /**
     * Boots the plugin.
     */
    void start() {
        Logger logger = plugin.getLogger();
        PluginSettings.load(plugin, DefaultSettings.YAML);

        this.scheduler = PlatformSchedulers.create(plugin);
        this.runtime = MCPackageRuntime.create(plugin, PackageConfig.from(plugin.getConfig(), plugin.getLogger()));
        MCPackageProvider provider = new MCPackageProvider(() -> this.runtime.services(), ServerPlugins::isInstalled);
        plugin.getServer().getServicesManager().register(MCPackageProvider.class, provider, plugin, ServicePriority.Normal);

        registerCommand(provider);

        // The tools are an extra: without MCAgents the commands keep running.
        AgentServices.find(plugin).ifPresent(service ->
                service.registerCategory(PackageTools.CATEGORY_ID, PackageTools.CATEGORY_DESCRIPTION));
        AgentServices.register(plugin, PackageTools.all(provider, new BukkitPackageToolPort(plugin, this.scheduler)));

        logger.info("MCPackage enabled with " + provider.platforms().size() + " platform(s).");
    }

    /**
     * Reads the settings again and rebuilds the runtime.
     *
     * @return True when the new settings are in use, false when the old ones stay.
     */
    private boolean reloadRuntime() {
        try {
            PluginSettings.load(plugin, DefaultSettings.YAML);
            this.runtime = MCPackageRuntime.create(plugin, PackageConfig.from(plugin.getConfig(), plugin.getLogger()));
            return true;
        } catch (RuntimeException e) {
            plugin.getLogger().log(Level.SEVERE, "Could not reload the settings.", e);
            return false;
        }
    }

    /**
     * Wires {@code /mcpackage} and its completer.
     */
    private void registerCommand(MCPackageProvider provider) {
        RunReporter reporter = new RunReporter(plugin, this.scheduler);
        List<Subcommand> subcommands = new ArrayList<>();
        subcommands.add(new HandleHelp(() -> subcommands));
        subcommands.add(new HandleSearch(provider, reporter, () -> this.runtime.config().searchLimit()));
        subcommands.add(new HandleList(provider, reporter));
        subcommands.add(new HandleInstall(provider, reporter));
        subcommands.add(new HandleUninstall(provider, reporter));
        subcommands.add(new HandleUpdate(provider, reporter));
        subcommands.add(new HandleReload(this::reloadRuntime));
        PackageCommand command = new PackageCommand(subcommands);
        PluginCommand registered = plugin.getCommand("mcpackage");
        if (registered == null) {
            plugin.getLogger().severe("plugin.yml declares no 'mcpackage' command; the command is unavailable.");
            return;
        }
        registered.setExecutor(command);
        registered.setTabCompleter(new PackageTabCompleter(command));
        PluginVersions.enable(plugin, "mcpackage", Permissions.VERSION);
        AgentCommands.enable(plugin, "mcpackage", "mcseere.mcpackage");
        PluginLogs.enable(plugin, "mcpackage", "mcseere.mcpackage");
    }

    /**
     * Shuts the plugin down. Runs in flight finish or are dropped with the
     * server; nothing needs saving, since every state write is already on disk.
     */
    void stop() {
        plugin.getServer().getServicesManager().unregisterAll(plugin);
        plugin.getLogger().info("MCPackage has been disabled.");
    }
}
