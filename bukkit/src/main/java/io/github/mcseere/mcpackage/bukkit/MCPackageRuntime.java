package io.github.mcseere.mcpackage.bukkit;

import io.github.mcseere.mcpackage.bukkit.bridge.mcagents.MCAgentsBridge;
import io.github.mcseere.mcpackage.bukkit.config.PackageConfig;
import io.github.mcseere.mcpackage.bukkit.platform.PlatformSupport;
import io.github.mcseere.mcpackage.bukkit.report.AgentLogAuthor;
import io.github.mcseere.mcpackage.bukkit.report.RunReporter;
import io.github.mcseere.mcpackage.common.http.JdkHttpTransport;
import io.github.mcseere.mcpackage.common.log.RunLogWriter;
import io.github.mcseere.mcpackage.common.provider.ProviderRegistry;
import io.github.mcseere.mcpackage.common.service.InstallService;
import io.github.mcseere.mcpackage.common.service.SearchService;
import io.github.mcseere.mcpackage.common.service.UpdateService;
import io.github.mcseere.mcpackage.common.state.PackageStateStore;
import org.bukkit.plugin.java.JavaPlugin;

import java.nio.file.Path;
import java.time.Clock;

/**
 * Everything built from one reading of {@code config.yml}.
 *
 * <p>The plugin holds one runtime and swaps it whole on {@code /package reload},
 * so a run in flight finishes on the settings it started with.</p>
 *
 * @param config   The settings.
 * @param registry The enabled providers.
 * @param store    The state files.
 * @param search   Searches across platforms.
 * @param install  Installs one package.
 * @param update   Updates the recorded packages.
 * @param reporter Sends and logs reports.
 */
public record MCPackageRuntime(PackageConfig config, ProviderRegistry registry, PackageStateStore store,
                               SearchService search, InstallService install, UpdateService update,
                               RunReporter reporter) {

    /**
     * Builds a runtime.
     *
     * @param plugin   The plugin.
     * @param platform The platform's schedulers.
     * @param config   The settings.
     * @param bridge   The bridge to MCAgents, bound or not.
     * @return The runtime.
     */
    public static MCPackageRuntime create(JavaPlugin plugin, PlatformSupport platform, PackageConfig config, MCAgentsBridge bridge) {
        String userAgent = "MCSeere/mcpackage/" + plugin.getDescription().getVersion() + " (github.com/MCSeere/mcpackage)";
        ProviderRegistry registry = ProviderRegistry.create(new JdkHttpTransport(config.timeout()), config.providers(), userAgent);
        Path data = plugin.getDataFolder().toPath();
        Path plugins = data.getParent();
        Path updateFolder = plugin.getServer().getUpdateFolderFile().toPath();
        PackageStateStore store = new PackageStateStore(data);
        Clock clock = Clock.systemDefaultZone();
        RunReporter reporter = new RunReporter(plugin, platform, new AgentLogAuthor(bridge, config.agentLogs(), config.agents()),
                new RunLogWriter(data.resolve("logs"), clock));
        return new MCPackageRuntime(config, registry, store, new SearchService(registry),
                new InstallService(registry, store, plugins, data.resolve("downloads"), clock),
                new UpdateService(registry, store, updateFolder, clock), reporter);
    }
}
