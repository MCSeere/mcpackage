package io.github.mcseere.mcpackage.bukkit.command.sub;

import io.github.mcseere.mcpackage.api.Permissions;
import org.bukkit.ChatColor;
import org.bukkit.command.CommandSender;

import java.util.List;
import java.util.function.Supplier;

/**
 * {@code /package help}: lists the subcommands the sender may use.
 */
public final class HandleHelp implements Subcommand {

    /**
     * Every subcommand, help included.
     */
    private final Supplier<List<Subcommand>> subcommands;

    /**
     * Builds the subcommand.
     *
     * @param subcommands Every subcommand, help included.
     */
    public HandleHelp(Supplier<List<Subcommand>> subcommands) {
        this.subcommands = subcommands;
    }

    @Override
    public String name() {
        return "help";
    }

    @Override
    public String permission() {
        return Permissions.HELP;
    }

    @Override
    public String usage() {
        return "";
    }

    @Override
    public String description() {
        return "Show this list.";
    }

    @Override
    public void run(CommandSender sender, String[] args) {
        sender.sendMessage(ChatColor.GOLD + "[MCPackage] Commands (alias /package):");
        for (Subcommand sub : this.subcommands.get()) {
            if (sender.hasPermission(sub.permission())) {
                sender.sendMessage(ChatColor.YELLOW + "/package " + sub.name() + (sub.usage().isEmpty() ? "" : " " + sub.usage())
                        + ChatColor.GRAY + " — " + sub.description());
            }
        }
        if (sender.hasPermission(Permissions.VERSION)) {
            sender.sendMessage(ChatColor.YELLOW + "/package version check" + ChatColor.GRAY + " — Check for a newer version of MCPackage.");
        }
    }
}
