package io.github.mcseere.mcpackage.foliamc;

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
 * Background work runs on the global async scheduler; work touching a player
 * runs on that player's own region, and work touching the console on the
 * global region.</p>
 */
public class FoliaPlatformSupport implements PlatformSupport {

    /**
     * Constructs the support object, for the FoliaMC entry point and for the
     * universal engine jar when it detects a FoliaMC server.
     */
    public FoliaPlatformSupport() {
    }

    /**
     * {@inheritDoc}
     *
     * <p>Runs work on Folia's global async scheduler.</p>
     */
    @Override
    public Executor createAsyncExecutor(JavaPlugin plugin) {
        return command -> Bukkit.getAsyncScheduler().runNow(plugin, task -> command.run());
    }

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
