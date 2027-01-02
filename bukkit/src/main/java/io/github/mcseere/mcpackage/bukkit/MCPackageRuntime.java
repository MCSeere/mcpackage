package io.github.mcseere.mcpackage.bukkit;

import io.github.mcseere.mcpackage.common.service.BuiltInPlugins;
import java.io.UncheckedIOException;
import io.github.mcengine.mclibs.api.agent.AgentReply;
import io.github.mcengine.mclibs.api.agent.AgentRequest;
import io.github.mcengine.mclibs.api.agent.AgentService;
import io.github.mcengine.mclibs.api.agent.Modality;
import io.github.mcengine.mclibs.api.agent.ToolCaller;
import io.github.mcengine.mclibs.bukkit.agent.AgentServices;
import io.github.mcengine.mclibs.bukkit.log.PluginLogs;
import io.github.mcengine.mclibs.bukkit.server.ServerType;
import io.github.mcengine.mclibs.bukkit.settings.LocalData;
import io.github.mcengine.mclibs.bukkit.settings.PlatformTokens;
import io.github.mcengine.mclibs.bukkit.settings.PluginSettings;
import io.github.mcengine.mclibs.common.http.JdkHttpTransport;
import io.github.mcseere.mcpackage.bukkit.config.PackageConfig;
import io.github.mcseere.mcpackage.bukkit.config.SettingsLatestVersions;
import io.github.mcseere.mcpackage.common.ai.AgentNoteReader;
import io.github.mcseere.mcpackage.common.ai.AiSettings;
import io.github.mcseere.mcpackage.common.ai.FileSelector;
import io.github.mcseere.mcpackage.common.ai.NoteReader;
import io.github.mcseere.mcpackage.common.ai.OpenRouterFileSelector;
import io.github.mcseere.mcpackage.common.provider.ProviderRegistry;
import io.github.mcseere.mcpackage.common.service.InstallService;
import io.github.mcseere.mcpackage.common.service.NoteService;
import io.github.mcseere.mcpackage.common.service.PackageLog;
import io.github.mcseere.mcpackage.common.service.PackageServices;
import io.github.mcseere.mcpackage.common.service.PlatformQueries;
import io.github.mcseere.mcpackage.common.service.RecordService;
import io.github.mcseere.mcpackage.common.service.SearchService;
import io.github.mcseere.mcpackage.common.service.UninstallService;
import io.github.mcseere.mcpackage.common.service.UpdateService;
import io.github.mcseere.mcpackage.common.state.LatestVersions;
import io.github.mcseere.mcpackage.common.state.VersionNotes;
import org.bukkit.plugin.java.JavaPlugin;

import java.nio.file.Path;
import java.time.Clock;
import java.time.Duration;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.CompletableFuture;

/**
 * Everything built from one reading of the settings.
 *
 * <p>The plugin holds one runtime and swaps it whole on {@code /package reload},
 * so a run in flight finishes on the settings it started with.</p>
 *
 * @param config   The settings.
 * @param services The services built from them.
 */
public record MCPackageRuntime(PackageConfig config, PackageServices services) {

    /**
     * The folder of the jars the server has to find as files, inside the data folder of MCLibs. No other plugin of
     * the family has files of its own.
     */
    private static final String JAR_FOLDER = "MCLibs/mcpackage";

    /**
     * The folder, inside the jar folder, that updates are staged in.
     */
    public static final String UPDATE_FOLDER = "update";

    /**
     * The folder, inside the jar folder, that {@code /package uninstall}
     * marks the jars to delete in.
     */
    public static final String UNINSTALL_FOLDER = "uninstall";

    /**
     * Builds a runtime.
     *
     * @param plugin The plugin.
     * @param config The settings.
     * @return The runtime.
     */
    public static MCPackageRuntime create(JavaPlugin plugin, PackageConfig config) {
        String userAgent = "MCSeere/mcpackage/" + plugin.getDescription().getVersion() + " (github.com/MCSeere/mcpackage)";
        ProviderRegistry registry = ProviderRegistry.create(new JdkHttpTransport(config.timeout()), config.providers(),
                (platform, project) -> PlatformTokens.find(platform.id(), project).orElse(""), userAgent);
        Path plugins = plugin.getDataFolder().toPath().getParent();
        Path jars = jarFolder(plugins);
        // MCPackage's own update folder; StagedUpdates swaps it in, not Bukkit.
        Path updateFolder = jars.resolve(UPDATE_FOLDER);
        VersionNotes store = new VersionNotes(LocalData.files(plugin));
        LatestVersions latest = new SettingsLatestVersions(PluginSettings.of(plugin.getName()).orElseThrow());
        NoteService notes = new NoteService(store, latest, createReader(plugin, config), plugins);
        Clock clock = Clock.systemDefaultZone();
        PackageLog log = new PackageLog(PluginLogs.of(plugin));
        registerBuiltIns(plugin, new BuiltInPlugins(store, plugins, updateFolder), log);
        FileSelector selector = createSelector(plugin, ServerType.current().displayName() + " "
                + plugin.getServer().getBukkitVersion(), config, userAgent);
        return new MCPackageRuntime(config, new PackageServices(new PlatformQueries(registry), new SearchService(registry),
                new InstallService(registry, store, plugins, jars.resolve("downloads"),
                        jars.resolve(UNINSTALL_FOLDER), clock, selector),
                new UninstallService(store, plugins, updateFolder, jars.resolve(UNINSTALL_FOLDER)),
                new UpdateService(registry, store, plugins, updateFolder, clock, selector, notes, latest),
                new RecordService(store, plugins), notes, log));
    }

    /**
     * Finds the folder of the staged jars.
     *
     * @param plugins The server's plugins folder.
     * @return The folder, which may not exist yet.
     */
    private static void registerBuiltIns(JavaPlugin plugin, BuiltInPlugins builtIns, PackageLog log) {
        try {
            log.saved(CompletableFuture.completedFuture(builtIns.register()));
        } catch (IllegalStateException | UncheckedIOException e) {
            plugin.getLogger().warning("Could not write the versions of MCLibs and MCPackage: " + e.getMessage());
        }
    }

    static Path jarFolder(Path plugins) {
        return plugins.resolve(JAR_FOLDER);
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
     * Builds what reads the notes a person or an agent wrote in their own words.
     *
     * @param plugin The plugin.
     * @param config The settings, for the model and the key.
     * @return The reader.
     */
    private static NoteReader createReader(JavaPlugin plugin, PackageConfig config) {
        return new AgentNoteReader(prompt -> AgentServices.find(plugin)
                .map(service -> service.send(AgentRequest.of(ToolCaller.SERVER,
                                config.agents().resolveModel(Modality.TEXT, Optional.of(service)), prompt)
                        .withToken(config.agents().resolveToken(Optional.of(service))).withTools(List.of()))
                        .thenApply(AgentReply::content))
                .orElseGet(() -> CompletableFuture.failedFuture(new IllegalStateException("MCAgents is not installed"))));
    }
}
