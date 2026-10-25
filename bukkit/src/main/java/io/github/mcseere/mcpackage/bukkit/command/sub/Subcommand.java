package io.github.mcseere.mcpackage.bukkit.command.sub;

import org.bukkit.command.CommandSender;

import java.util.List;

/**
 * One {@code /mcpackage} subcommand.
 *
 * <p>The command checks {@link #permission()} before {@link #run} is called,
 * so a subcommand never runs for a sender without its node.</p>
 */
public interface Subcommand {

    /**
     * Gets the name typed after {@code /package}.
     *
     * @return The name.
     */
    String name();

    /**
     * Gets the node a sender must hold.
     *
     * @return The permission node.
     */
    String permission();

    /**
     * Gets the arguments, for help and usage messages.
     *
     * @return The usage after the name, such as {@code [check]}; empty for none.
     */
    String usage();

    /**
     * Gets what the subcommand does, in one line.
     *
     * @return The description.
     */
    String description();

    /**
     * Runs the subcommand. Long work must not block the calling thread.
     *
     * @param sender The sender, already checked against the node.
     * @param args   The arguments after the subcommand's name.
     */
    void run(CommandSender sender, String[] args);

    /**
     * Suggests the next argument.
     *
     * @param sender The sender.
     * @param args   The arguments after the subcommand's name, the last one partial.
     * @return The suggestions; empty for none.
     */
    default List<String> complete(CommandSender sender, String[] args) {
        return List.of();
    }
}
