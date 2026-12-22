package io.github.mcseere.mcpackage.engine;

import io.github.mcseere.mcpackage.bukkit.platform.PlatformSupport;
import org.bukkit.Bukkit;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Entity;
import org.bukkit.plugin.java.JavaPlugin;

import java.util.concurrent.Executor;

/**
 * FoliaMC platform support: Folia's region-aware schedulers.
 *
 * <p>Folia has no main thread, so the Bukkit scheduler does not exist there.
 * Work touching a player runs on that player's own region, and work touching
 * the console on the global region.</p>
 */
final class FoliaPlatformSupport implements PlatformSupport {

    /**
     * {@inheritDoc}
     *
     * <p>Runs work on the sender's entity scheduler when it is an entity, and
     * on the global region scheduler otherwise. A player who leaves before the
     * work runs is simply skipped.</p>
     */
    @Override
    public Executor createSenderExecutor(JavaPlugin plugin, CommandSender sender) {
        if (sender instanceof Entity entity) {
            return command -> entity.getScheduler().run(plugin, task -> command.run(), null);
        }
        return command -> Bukkit.getGlobalRegionScheduler().execute(plugin, command);
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public String serverType() {
        return "Folia";
    }
}
