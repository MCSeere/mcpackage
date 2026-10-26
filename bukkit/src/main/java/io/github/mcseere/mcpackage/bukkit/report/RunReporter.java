package io.github.mcseere.mcpackage.bukkit.report;

import io.github.mcseere.mcpackage.bukkit.platform.PlatformSupport;
import io.github.mcseere.mcpackage.common.report.RunReport;
import org.bukkit.ChatColor;
import org.bukkit.command.CommandSender;
import org.bukkit.plugin.java.JavaPlugin;

import java.util.ArrayList;
import java.util.List;

/**
 * Sends a finished run's report to whoever started it.
 *
 * <p>A run may be started by a player, the console, or an agent dispatching the
 * command in the background; in every case the sender gets the report. Messages
 * go through the platform's sender executor, because a run finishes on an HTTP
 * client thread. MCPackage keeps no log of its own: server-wide logging is
 * MCLog's job.</p>
 */
public final class RunReporter {

    /**
     * The longest report sent to chat, in lines.
     */
    private static final int MAX_CHAT_LINES = 30;

    /**
     * The plugin the work is scheduled for.
     */
    private final JavaPlugin plugin;

    /**
     * The platform's schedulers.
     */
    private final PlatformSupport platform;

    /**
     * Builds the reporter.
     *
     * @param plugin   The plugin the work is scheduled for.
     * @param platform The platform's schedulers.
     */
    public RunReporter(JavaPlugin plugin, PlatformSupport platform) {
        this.plugin = plugin;
        this.platform = platform;
    }

    /**
     * Sends a report to its sender.
     *
     * @param sender The sender who started the run.
     * @param report The report.
     */
    public void deliver(CommandSender sender, RunReport report) {
        List<String> messages = new ArrayList<>();
        messages.add((report.hasFailures() ? ChatColor.YELLOW : ChatColor.GREEN) + "[MCPackage] " + report.summary());
        List<String> lines = report.lines();
        for (int i = 0; i < Math.min(lines.size(), MAX_CHAT_LINES); i++) {
            messages.add(ChatColor.GRAY + " - " + lines.get(i));
        }
        if (lines.size() > MAX_CHAT_LINES) {
            messages.add(ChatColor.GRAY + " ... and " + (lines.size() - MAX_CHAT_LINES) + " more.");
        }
        send(sender, messages);
    }

    /**
     * Sends messages to a sender on the thread that may touch them.
     *
     * @param sender   The sender.
     * @param messages The messages, in order.
     */
    public void send(CommandSender sender, List<String> messages) {
        if (!this.plugin.isEnabled()) {
            return;
        }
        this.platform.createSenderExecutor(this.plugin, sender).execute(() -> messages.forEach(sender::sendMessage));
    }
}
