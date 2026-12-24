package io.github.mcseere.mcpackage.bukkit.command.sub;

import io.github.mcseere.mcpackage.api.Permissions;
import io.github.mcseere.mcpackage.bukkit.report.RunReporter;
import io.github.mcseere.mcpackage.common.MCPackageProvider;
import org.bukkit.ChatColor;
import org.bukkit.command.CommandSender;

import java.util.List;

/**
 * {@code /package update [check]}: checks every package MCPackage recorded and
 * downloads the newer ones into the update folder, or with {@code check} only
 * reports them. Runs in the background, then reports to the sender and logs.
 */
public final class HandleUpdate implements Subcommand {

    /**
     * The argument that makes the run a check only.
     */
    private static final String CHECK = "check";

    private final MCPackageProvider provider;

    private final RunReporter reporter;

    /**
     * @param provider MCPackage's API.
     * @param reporter Sends the report to the sender.
     */
    public HandleUpdate(MCPackageProvider provider, RunReporter reporter) {
        this.provider = provider;
        this.reporter = reporter;
    }

    @Override
    public String name() {
        return "update";
    }

    @Override
    public String permission() {
        return Permissions.UPDATE;
    }

    @Override
    public String usage() {
        return "[check]";
    }

    @Override
    public String description() {
        return "Update the recorded plugins, or only check them.";
    }

    @Override
    public void run(CommandSender sender, String[] args) {
        boolean apply = !(args.length > 0 && CHECK.equalsIgnoreCase(args[0]));
        sender.sendMessage(ChatColor.GRAY + "[MCPackage] " + (apply ? "Updating" : "Checking") + " the recorded plugins...");
        this.provider.update(apply).thenAccept(report -> this.reporter.deliver(sender, report));
    }

    @Override
    public List<String> complete(CommandSender sender, String[] args) {
        return (args.length == 1) ? Arguments.matching(List.of(CHECK), args[0]) : List.of();
    }
}
