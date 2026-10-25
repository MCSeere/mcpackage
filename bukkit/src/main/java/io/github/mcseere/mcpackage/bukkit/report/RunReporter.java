package io.github.mcseere.mcpackage.bukkit.report;

import io.github.mcseere.mcpackage.bukkit.platform.PlatformSupport;
import io.github.mcseere.mcpackage.common.log.RunLogWriter;
import io.github.mcseere.mcpackage.common.report.RunReport;
import org.bukkit.ChatColor;
import org.bukkit.command.CommandSender;
import org.bukkit.plugin.java.JavaPlugin;

import java.io.IOException;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.logging.Level;

/**
 * Sends a finished run's report to whoever started it, and logs it.
 *
 * <p>A run may be started by a player, the console, or an agent dispatching the
 * command in the background; in every case the sender gets the report and the
 * run gets an entry in {@code logs/{date}.md}. Messages go through the
 * platform's sender executor, because a run finishes on an HTTP client thread.</p>
 */
public final class RunReporter {

    /**
     * The longest report sent to chat, in lines; the log keeps every line.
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
     * Writes the entry text.
     */
    private final AgentLogAuthor author;

    /**
     * Appends the entries.
     */
    private final RunLogWriter log;

    /**
     * Builds the reporter.
     *
     * @param plugin   The plugin the work is scheduled for.
     * @param platform The platform's schedulers.
     * @param author   Writes the entry text.
     * @param log      Appends the entries.
     */
    public RunReporter(JavaPlugin plugin, PlatformSupport platform, AgentLogAuthor author, RunLogWriter log) {
        this.plugin = plugin;
        this.platform = platform;
        this.author = author;
        this.log = log;
    }

    /**
     * Sends a report to its sender, then logs it and tells the sender where.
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
            messages.add(ChatColor.GRAY + " ... and " + (lines.size() - MAX_CHAT_LINES) + " more in the log.");
        }
        send(sender, messages);
        log(sender.getName(), report).thenAccept(file -> {
            if (file != null) {
                send(sender, List.of(ChatColor.GRAY + "[MCPackage] Logged to logs/" + file.getFileName() + "."));
            }
        });
    }

    /**
     * Logs a report without telling anyone, for runs no sender is waiting on.
     *
     * @param sender Who the run was for.
     * @param report The report.
     * @return A future completing with the log file, or null when it could not be written.
     */
    public CompletableFuture<Path> log(String sender, RunReport report) {
        return this.author.compose(report, sender).thenApplyAsync(body -> {
            try {
                return this.log.append(report.action(), sender, body);
            } catch (IOException e) {
                this.plugin.getLogger().log(Level.WARNING, "Could not write the MCPackage log.", e);
                return null;
            }
        }, this.platform.createAsyncExecutor(this.plugin));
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
