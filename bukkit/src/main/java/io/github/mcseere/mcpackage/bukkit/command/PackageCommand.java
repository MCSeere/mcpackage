package io.github.mcseere.mcpackage.bukkit.command;

import io.github.mcseere.mcpackage.bukkit.Permissions;
import io.github.mcseere.mcpackage.bukkit.command.sub.Subcommand;
import org.bukkit.ChatColor;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.jetbrains.annotations.NotNull;

import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.Optional;

/**
 * {@code /mcpackage}, alias {@code /package}: dispatches to a subcommand after
 * checking its permission.
 *
 * <p>Every path through the command needs a node: no arguments runs
 * {@code help}, which needs {@code mcseere.mcpackage.help}, and an unknown
 * subcommand is answered only to a sender allowed to see the help. Any sender
 * may run it — a player, the console, or an agent dispatching it in the
 * background — and the report goes back to whoever did.</p>
 */
public final class PackageCommand implements CommandExecutor {

    /**
     * The subcommands, help first.
     */
    private final List<Subcommand> subcommands;

    /**
     * Builds the command.
     *
     * @param subcommands The subcommands, help first.
     */
    public PackageCommand(List<Subcommand> subcommands) {
        this.subcommands = List.copyOf(subcommands);
    }

    /**
     * Finds a subcommand by name.
     *
     * @param name The name, in any case.
     * @return The subcommand, or empty.
     */
    Optional<Subcommand> find(String name) {
        String key = name.toLowerCase(Locale.ROOT);
        return this.subcommands.stream().filter(s -> s.name().equals(key)).findFirst();
    }

    /**
     * Gets the subcommands.
     *
     * @return The subcommands, help first.
     */
    List<Subcommand> subcommands() {
        return this.subcommands;
    }

    @Override
    public boolean onCommand(@NotNull CommandSender sender, @NotNull Command command, @NotNull String label, @NotNull String[] args) {
        String name = (args.length == 0) ? "help" : args[0];
        Optional<Subcommand> sub = find(name);
        if (sub.isEmpty()) {
            Subcommand help = this.subcommands.get(0);
            if (Permissions.check(sender, help.permission())) {
                sender.sendMessage(ChatColor.RED + "[MCPackage] Unknown subcommand '" + name + "'.");
                help.run(sender, new String[0]);
            }
            return true;
        }
        if (Permissions.check(sender, sub.get().permission())) {
            sub.get().run(sender, (args.length == 0) ? args : Arrays.copyOfRange(args, 1, args.length));
        }
        return true;
    }
}
