package io.github.mcseere.mcpackage.bukkit;

import io.github.mcengine.mclibs.api.agent.AgentService;
import io.github.mcengine.mclibs.api.agent.Modality;
import io.github.mcengine.mclibs.bukkit.agent.AgentServices;
import io.github.mcengine.mclibs.bukkit.scheduler.PlatformScheduler;
import io.github.mcseere.mcpackage.bukkit.config.PackageConfig;
import io.github.mcseere.mcpackage.bukkit.report.RunReporter;
import io.github.mcseere.mcpackage.common.ai.AiSettings;
import io.github.mcseere.mcpackage.common.ai.FileSelector;
import io.github.mcseere.mcpackage.common.ai.OpenRouterFileSelector;
import io.github.mcseere.mcpackage.common.central.CentralPackageStates;
import io.github.mcseere.mcpackage.common.central.ServerId;
import io.github.mcseere.mcpackage.common.http.JdkHttpTransport;
import io.github.mcseere.mcpackage.common.provider.ProviderRegistry;
import io.github.mcseere.mcpackage.common.service.InstallService;
import io.github.mcseere.mcpackage.common.service.SearchService;
import io.github.mcseere.mcpackage.common.service.UninstallService;
import io.github.mcseere.mcpackage.common.service.UpdateService;
import io.github.mcseere.mcpackage.common.state.PackageStateStore;
import io.github.mcseere.mcpackage.common.state.PackageStates;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.plugin.java.JavaPlugin;

import java.nio.file.Path;
import java.time.Clock;
import java.time.Duration;
import java.util.Locale;
import java.util.Optional;
import java.util.UUID;

/**
 * Everything built from one reading of {@code config.yml}.
 *
 * <p>The plugin holds one runtime and swaps it whole on {@code /package reload},
 * so a run in flight finishes on the settings it started with.</p>
 *
 * @param config   The settings.
 * @param registry The enabled providers.
 * @param store    Where installed package records are kept: the state files, or the central server.
 * @param selector Asks the configured AI which file of a release to download.
 * @param search   Searches across platforms.
 * @param install  Installs one package.
 * @param uninstall Uninstalls one recorded package.
 * @param update   Updates the recorded packages.
 * @param reporter Sends reports to their senders.
 */
public record MCPackageRuntime(PackageConfig config, ProviderRegistry registry, PackageStates store,
                               FileSelector selector,
                               SearchService search, InstallService install, UninstallService uninstall,
                               UpdateService update,
                               RunReporter reporter) {

    /**
     * The folder, inside MCPackage's data folder, that updates are staged in.
     */
    public static final String UPDATE_FOLDER = "update";

    /**
     * The folder, inside MCPackage's data folder, that {@code /package uninstall}
     * marks the jars to delete in.
     */
    public static final String UNINSTALL_FOLDER = "uninstall";

    /**
     * Builds a runtime.
     *
     * @param plugin    The plugin.
     * @param scheduler The server's schedulers.
     * @param config    The settings.
     * @return The runtime.
     */
    public static MCPackageRuntime create(JavaPlugin plugin, PlatformScheduler scheduler, PackageConfig config) {
        String userAgent = "MCSeere/mcpackage/" + plugin.getDescription().getVersion() + " (github.com/MCSeere/mcpackage)";
        ProviderRegistry registry = ProviderRegistry.create(new JdkHttpTransport(config.timeout()), config.providers(), userAgent);
        Path data = plugin.getDataFolder().toPath();
        Path plugins = data.getParent();
        // MCPackage's own update folder; MCPackagePlugin swaps it in, not Bukkit.
        Path updateFolder = data.resolve(UPDATE_FOLDER);
        PackageStates store = createStore(plugin, data);
        Clock clock = Clock.systemDefaultZone();
        RunReporter reporter = new RunReporter(plugin, scheduler);
        FileSelector selector = createSelector(plugin, ServerType.name(scheduler.isRegionized()) + " "
                + plugin.getServer().getBukkitVersion(), config, userAgent);
        return new MCPackageRuntime(config, registry, store, selector, new SearchService(registry),
                new InstallService(registry, store, plugins, data.resolve("downloads"), clock, selector),
                new UninstallService(store, plugins, updateFolder, data.resolve(UNINSTALL_FOLDER)),
                new UpdateService(registry, store, plugins, updateFolder, clock, selector), reporter);
    }

    /**
     * Builds the selector that asks the AI which file to download.
     *
     * <p>The model and key come from {@code agents.text} and {@code agents.token},
     * where {@code global} means MCAgents' own, and the endpoint from MCAgents'
     * {@code openrouter.url}. They are resolved on every request rather than
     * here, because MCAgents may set its key after this plugin enabled. A model
     * answers slower than a platform API, so its request may take at least a
     * minute.</p>
     *
     * @param plugin     The plugin.
     * @param serverType The server software and its version, for the AI.
     * @param config     The settings.
     * @param userAgent  The User-Agent header sent with each request.
     * @return The selector.
     */
    private static FileSelector createSelector(JavaPlugin plugin, String serverType, PackageConfig config, String userAgent) {
        Duration timeout = config.timeout().compareTo(Duration.ofSeconds(60)) < 0 ? Duration.ofSeconds(60) : config.timeout();
        return new OpenRouterFileSelector(new JdkHttpTransport(timeout),
                () -> {
                    Optional<AgentService> service = AgentServices.find(plugin);
                    return new AiSettings(service.map(AgentService::url).orElse(""),
                            config.agents().resolveModel(Modality.TEXT, service), config.agents().resolveToken(service));
                },
                serverType, userAgent);
    }

    /**
     * Builds the store the installed package records are kept in, from {@code database.type}.
     *
     * <p>{@code file} (the default) keeps one JSON file per platform in the data folder.
     * {@code central} keeps them on the central server named by the top-level
     * {@code central_server} block, under this server's own id from {@code server-id.txt}.</p>
     *
     * @param plugin The plugin, for its configuration and logger.
     * @param data   The plugin's data folder.
     * @return The store.
     */
    private static PackageStates createStore(JavaPlugin plugin, Path data) {
        FileConfiguration config = plugin.getConfig();
        String type = config.getString("database.type", "file").trim().toLowerCase(Locale.ROOT);
        if (!type.equals("central")) {
            if (!type.equals("file")) {
                plugin.getLogger().warning("Unknown database.type '" + type + "'; keeping package records in files.");
            }
            return new PackageStateStore(data);
        }
        UUID serverId = ServerId.load(data);
        String url = config.getString("central_server.url", "");
        plugin.getLogger().info("Keeping package records on the central server at " + url + " as server " + serverId);
        return new CentralPackageStates(url, config.getString("central_server.token", ""),
                config.getInt("central_server.timeout_seconds", 120), serverId);
    }
}
