package io.github.mcseere.mcpackage.bukkit.platform;

import org.bukkit.Bukkit;
import org.bukkit.command.CommandSender;
import org.bukkit.plugin.java.JavaPlugin;

import java.util.concurrent.Executor;

/**
 * SpigotMC and PaperMC support: the Bukkit scheduler, with one main thread.
 *
 * @param serverType The server software's name, {@code Spigot} or {@code Paper}.
 */
public record BukkitPlatformSupport(String serverType) implements PlatformSupport {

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
}
