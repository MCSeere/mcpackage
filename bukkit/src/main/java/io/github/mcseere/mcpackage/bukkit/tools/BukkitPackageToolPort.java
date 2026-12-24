package io.github.mcseere.mcpackage.bukkit.tools;

import io.github.mcengine.mclibs.api.agent.ToolCaller;
import io.github.mcengine.mclibs.bukkit.scheduler.PlatformScheduler;
import io.github.mcseere.mcpackage.api.ProviderException;
import io.github.mcseere.mcpackage.bukkit.ServerPlugins;
import io.github.mcseere.mcpackage.tools.PackageToolPort;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.plugin.java.JavaPlugin;

import java.util.UUID;
import java.util.concurrent.CompletableFuture;

/**
 * The tools' view of the running server.
 *
 * <p>A player's permission is checked on the thread that owns the
 * player, which on Folia is their region.</p>
 */
public final class BukkitPackageToolPort implements PackageToolPort {

    /**
     * The plugin.
     */
    private final JavaPlugin plugin;

    /**
     * The server's schedulers.
     */
    private final PlatformScheduler scheduler;

    /**
     * Builds the port.
     *
     * @param plugin    The plugin.
     * @param scheduler The server's schedulers.
     */
    public BukkitPackageToolPort(JavaPlugin plugin, PlatformScheduler scheduler) {
        this.plugin = plugin;
        this.scheduler = scheduler;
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
        if (this.scheduler.owns(player)) {
            return CompletableFuture.completedFuture(player.hasPermission(permission));
        }
        CompletableFuture<Boolean> allowed = new CompletableFuture<>();
        this.scheduler.runForEntity(player, () -> allowed.complete(player.hasPermission(permission)),
                () -> allowed.complete(false));
        return allowed;
    }

    @Override
    public boolean isPluginInstalled(String pluginName) {
        return ServerPlugins.isInstalled(pluginName);
    }
}
