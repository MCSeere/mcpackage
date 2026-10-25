package io.github.mcseere.mcpackage.bukkit.tools;

import io.github.mcseere.mcpackage.api.IPlatformProvider;
import io.github.mcseere.mcpackage.api.ProviderException;
import io.github.mcseere.mcpackage.api.ProviderException.Reason;
import io.github.mcseere.mcpackage.api.model.InstalledPackage;
import io.github.mcseere.mcpackage.api.model.PlatformType;
import io.github.mcseere.mcpackage.bukkit.MCPackageRuntime;
import io.github.mcseere.mcpackage.bukkit.ServerPlugins;
import io.github.mcseere.mcpackage.bukkit.platform.PlatformSupport;
import io.github.mcseere.mcpackage.common.report.RunReport;
import io.github.mcseere.mcpackage.common.service.InstallReport;
import io.github.mcseere.mcpackage.tools.PackageToolPort;
import io.github.mcseere.mcpackage.tools.ToolCaller;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.plugin.java.JavaPlugin;

import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.function.Supplier;

/**
 * The tools' view of the running server.
 *
 * <p>It always reads the current runtime, so a reload takes effect for the
 * tools too. A player's permission is checked on the thread that owns the
 * player, which on Folia is their region.</p>
 */
public final class BukkitPackageToolPort implements PackageToolPort {

    /**
     * The plugin.
     */
    private final JavaPlugin plugin;

    /**
     * The platform's schedulers.
     */
    private final PlatformSupport platform;

    /**
     * The current runtime.
     */
    private final Supplier<MCPackageRuntime> runtime;

    /**
     * Builds the port.
     *
     * @param plugin   The plugin.
     * @param platform The platform's schedulers.
     * @param runtime  The current runtime.
     */
    public BukkitPackageToolPort(JavaPlugin plugin, PlatformSupport platform, Supplier<MCPackageRuntime> runtime) {
        this.plugin = plugin;
        this.platform = platform;
        this.runtime = runtime;
    }

    @Override
    public Optional<IPlatformProvider> provider(PlatformType platform) {
        return this.runtime.get().registry().get(platform);
    }

    @Override
    public CompletableFuture<Boolean> isAllowed(ToolCaller caller, String permission) {
        if (!this.plugin.isEnabled() || caller == null) {
            return CompletableFuture.completedFuture(false);
        }
        if (caller.isServer()) {
            return CompletableFuture.completedFuture(true);
        }
        UUID uuid = caller.playerUuid().orElse(null);
        Player player = (uuid == null) ? null : Bukkit.getPlayer(uuid);
        if (player == null) {
            return CompletableFuture.completedFuture(false);
        }
        CompletableFuture<Boolean> allowed = new CompletableFuture<>();
        this.platform.createSenderExecutor(this.plugin, player).execute(() -> allowed.complete(player.hasPermission(permission)));
        return allowed;
    }

    @Override
    public Optional<InstalledPackage> installed(PlatformType platform, String projectId) {
        try {
            return this.runtime.get().store().find(platform, projectId);
        } catch (IllegalStateException e) {
            return Optional.empty();
        }
    }

    @Override
    public boolean isPluginInstalled(String pluginName) {
        return ServerPlugins.isInstalled(pluginName);
    }

    @Override
    public CompletableFuture<InstallReport> install(PlatformType platform, String projectId, String version, String targetFile) {
        // The agent records the install itself with the record tool.
        return this.runtime.get().install().install(platform, projectId, version, targetFile, false, this::isPluginInstalled);
    }

    @Override
    public void recordPackage(InstalledPackage record) {
        MCPackageRuntime current = this.runtime.get();
        Path jar = current.install().pluginsDirectory().resolve(record.fileName()).normalize();
        if (!jar.getParent().equals(current.install().pluginsDirectory().normalize()) || !Files.isRegularFile(jar)) {
            throw new ProviderException(Reason.NOT_FOUND, "There is no " + record.fileName()
                    + " in the plugins folder; download it first.");
        }
        try {
            current.store().record(record);
        } catch (IllegalStateException | UncheckedIOException e) {
            throw new ProviderException(Reason.STORAGE, e.getMessage(), e);
        }
    }

    @Override
    public void log(ToolCaller caller, RunReport report) {
        String who = "AI tool for " + (caller.isServer() ? "the server" : caller.accountType() + " " + caller.accountUuid());
        this.runtime.get().reporter().log(who, report);
    }
}
