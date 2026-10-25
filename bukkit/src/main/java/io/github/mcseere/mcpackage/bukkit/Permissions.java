package io.github.mcseere.mcpackage.bukkit;

import org.bukkit.ChatColor;
import org.bukkit.command.CommandSender;

/**
 * The permission guard every {@code /mcpackage} subcommand runs first.
 *
 * <p>The nodes themselves are named once, in
 * {@link io.github.mcseere.mcpackage.api.Permissions}, and declared with their
 * defaults in {@code plugin.yml}. Every subcommand has its own node, help
 * included, and every node defaults to {@code op}: the plugin changes what a
 * server runs, so nothing is open by default.</p>
 */
public final class Permissions {

    /**
     * Prevents instantiation: this class is a holder of a static check.
     */
    private Permissions() {
    }

    /**
     * Checks a sender against a node, telling them when they are refused.
     *
     * @param sender     The sender running the command.
     * @param permission The node the command requires.
     * @return True when the sender holds the node, false when they were refused.
     */
    public static boolean check(CommandSender sender, String permission) {
        if (sender.hasPermission(permission)) {
            return true;
        }
        sender.sendMessage(ChatColor.RED + "[MCPackage] You do not have permission to use this command (" + permission + ").");
        return false;
    }
}
