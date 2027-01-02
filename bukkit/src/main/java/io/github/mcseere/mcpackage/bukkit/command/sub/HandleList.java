package io.github.mcseere.mcpackage.bukkit.command.sub;

import io.github.mcseere.mcpackage.api.Permissions;
import io.github.mcseere.mcpackage.api.model.InstalledPackage;
import io.github.mcseere.mcpackage.bukkit.report.RunReporter;
import io.github.mcseere.mcpackage.common.MCPackageProvider;
import org.bukkit.ChatColor;
import org.bukkit.command.CommandSender;

import java.util.ArrayList;
import java.util.List;

/**
 * {@code /package list}: names the packages MCPackage recorded. Reads in the
 * background, then answers the sender.
 */
public final class HandleList implements Subcommand {

    private final MCPackageProvider provider;

    private final RunReporter reporter;

    /**
     * @param provider MCPackage's API.
     * @param reporter Sends the answer to the sender.
     */
    public HandleList(MCPackageProvider provider, RunReporter reporter) {
        this.provider = provider;
        this.reporter = reporter;
    }

    @Override
    public String name() {
        return "list";
    }

    @Override
    public String permission() {
        return Permissions.LIST;
    }

    @Override
    public String usage() {
        return "";
    }

    @Override
    public String description() {
        return "List the recorded plugins.";
    }

    @Override
    public void run(CommandSender sender, String[] args) {
        this.provider.installedPackages().whenComplete((packages, failure) -> {
            if (failure != null) {
                this.reporter.send(sender, List.of(ChatColor.RED + "[MCPackage] Could not read the records; see the console."));
                return;
            }
            List<String> lines = new ArrayList<>();
            lines.add(ChatColor.GOLD + "[MCPackage] " + packages.size() + " recorded plugin(s).");
            for (InstalledPackage installed : packages) {
                lines.add(ChatColor.YELLOW + installed.platform().id() + " " + installed.projectId()
                        + ChatColor.GRAY + " " + installed.version() + " (" + installed.fileName() + ")");
            }
            this.reporter.send(sender, lines);
        });
    }
}
