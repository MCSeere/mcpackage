package io.github.mcseere.mcpackage.bukkit.command.sub;

import io.github.mcseere.mcpackage.api.Permissions;
import io.github.mcseere.mcpackage.api.model.InstalledPackage;
import io.github.mcseere.mcpackage.api.model.PlatformType;
import io.github.mcseere.mcpackage.bukkit.report.RunReporter;
import io.github.mcseere.mcpackage.common.MCPackageProvider;
import org.bukkit.ChatColor;
import org.bukkit.command.CommandSender;

import java.util.List;
import java.util.Optional;

/**
 * {@code /package uninstall <platform> <project>}: removes the record of a
 * plugin MCPackage installed, discards an update staged for it, and marks its
 * jar, which is deleted when the server stops. Runs in the background, then
 * reports to the sender and logs.
 */
public final class HandleUninstall implements Subcommand {

    private final MCPackageProvider provider;

    private final RunReporter reporter;

    /**
     * @param provider MCPackage's API.
     * @param reporter Sends the report to the sender.
     */
    public HandleUninstall(MCPackageProvider provider, RunReporter reporter) {
        this.provider = provider;
        this.reporter = reporter;
    }

    @Override
    public String name() {
        return "uninstall";
    }

    @Override
    public String permission() {
        return Permissions.UNINSTALL;
    }

    @Override
    public String usage() {
        return "<platform> <project>";
    }

    @Override
    public String description() {
        return "Uninstall a recorded plugin; it is gone from the next restart.";
    }

    @Override
    public void run(CommandSender sender, String[] args) {
        Optional<PlatformType> platform = Arguments.platform(sender, this, args);
        if (platform.isEmpty()) {
            return;
        }
        sender.sendMessage(ChatColor.GRAY + "[MCPackage] Uninstalling " + args[1] + " from " + platform.get().displayName() + "...");
        this.provider.uninstall(platform.get(), args[1])
                .thenAccept(report -> this.reporter.deliver(sender, report));
    }

    @Override
    public List<String> complete(CommandSender sender, String[] args) {
        if (args.length == 1) {
            return Arguments.matching(Arguments.platformIds(), args[0]);
        }
        Optional<PlatformType> platform = PlatformType.fromId(args[0]);
        if (args.length != 2 || platform.isEmpty()) {
            return List.of();
        }
        return Arguments.matching(this.provider.localPackages(platform.get()).stream()
                .map(InstalledPackage::projectId).toList(), args[1]);
    }
}
