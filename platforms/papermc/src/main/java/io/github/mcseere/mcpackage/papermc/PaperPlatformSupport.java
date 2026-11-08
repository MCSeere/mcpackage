package io.github.mcseere.mcpackage.papermc;

import io.github.mcseere.mcpackage.bukkit.platform.PlatformSupport;
import org.bukkit.Bukkit;
import org.bukkit.command.CommandSender;
import org.bukkit.plugin.java.JavaPlugin;

import java.util.concurrent.Executor;

/**
 * PaperMC platform support: the Bukkit scheduler, with one main thread.
 */
public class PaperPlatformSupport implements PlatformSupport {

    /**
     * Constructs the support object, for the PaperMC entry point and for the
     * universal engine jar when it detects a PaperMC server.
     */
    public PaperPlatformSupport() {
    }

    /**
     * {@inheritDoc}
     *
     * <p>Runs work on the asynchronous Bukkit scheduler.</p>
     */
    @Override
    public Executor createAsyncExecutor(JavaPlugin plugin) {
        return command -> Bukkit.getScheduler().runTaskAsynchronously(plugin, command);
    }

    /**
     * {@inheritDoc}
     *
     * <p>Runs work on the main thread, where every sender may be touched.</p>
     */
    @Override
    public Executor createSenderExecutor(JavaPlugin plugin, CommandSender sender) {
        return command -> {
            if (Bukkit.isPrimaryThread()) {
                command.run();
            } else {
                Bukkit.getScheduler().runTask(plugin, command);
            }
        };
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public String serverType() {
        return "Paper";
    }
}
