package io.github.mcseere.mcpackage.bukkit.platform;

import org.bukkit.command.CommandSender;
import org.bukkit.plugin.java.JavaPlugin;

import java.util.concurrent.Executor;

/**
 * The behaviour that genuinely differs between server platforms, behind one
 * interface.
 *
 * <p>What differs is scheduling: SpigotMC and PaperMC have one main thread and
 * one scheduler, while Folia has no main thread and runs each player on their
 * own region. That is platform API, so it is implemented in a platform module
 * and never named here. A per-platform plugin returns its own implementation
 * from {@code AbstractMCPackagePlugin.createPlatformSupport()}, and the universal
 * engine jar detects the running server and returns the matching one.</p>
 */
public interface PlatformSupport {

    /**
     * Creates the executor that runs work off the main thread.
     *
     * @param plugin The plugin the work is scheduled for.
     * @return The platform's asynchronous executor.
     */
    Executor createAsyncExecutor(JavaPlugin plugin);

    /**
     * Creates the executor that runs work where a sender may be touched: the
     * main thread on SpigotMC and PaperMC, and on Folia the player's own region
     * or, for the console and other non-entity senders, the global region.
     *
     * <p>Messages to a sender and permission checks on a player go through it,
     * because the replies of a run arrive on HTTP client threads.</p>
     *
     * @param plugin The plugin the work is scheduled for.
     * @param sender The sender the work touches.
     * @return The executor.
     */
    Executor createSenderExecutor(JavaPlugin plugin, CommandSender sender);

    /**
     * Names the server software this support is for, as the AI that chooses a
     * download's file is told it: {@code Folia}, {@code Paper} or {@code Spigot}.
     *
     * @return The server type.
     */
    String serverType();
}
