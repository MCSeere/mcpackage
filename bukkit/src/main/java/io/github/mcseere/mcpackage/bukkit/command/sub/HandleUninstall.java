package io.github.mcseere.mcpackage.bukkit.command.sub;

import io.github.mcseere.mcpackage.api.Permissions;
import io.github.mcseere.mcpackage.api.model.InstalledPackage;
import io.github.mcseere.mcpackage.api.model.PlatformType;
import io.github.mcseere.mcpackage.bukkit.MCPackageRuntime;
import io.github.mcseere.mcpackage.common.state.PackageStateStore;
import org.bukkit.ChatColor;
import org.bukkit.command.CommandSender;

import java.util.List;
import java.util.Optional;
import java.util.function.Supplier;

/**
 * {@code /package uninstall <platform> <project>}: removes the record of a
 * plugin MCPackage installed, discards an update staged for it, and marks its
 * jar, which is deleted when the server stops. Runs in the background, then
 * reports to the sender and logs.
 */
public final class HandleUninstall implements Subcommand {

    /**
     * The current runtime.
     */
    private final Supplier<MCPackageRuntime> runtime;

    /**
     * Builds the subcommand.
     *
     * @param runtime The current runtime.
     */
    public HandleUninstall(Supplier<MCPackageRuntime> runtime) {
        this.runtime = runtime;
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
        Optional<PlatformType> platform = (args.length >= 2) ? PlatformType.fromId(args[0]) : Optional.empty();
        if (platform.isEmpty()) {
            sender.sendMessage(ChatColor.RED + "[MCPackage] Usage: /package uninstall " + usage()
                    + " — platform is one of " + String.join(", ", Arguments.platformIds()) + ".");
            return;
        }
        MCPackageRuntime current = this.runtime.get();
        sender.sendMessage(ChatColor.GRAY + "[MCPackage] Uninstalling " + args[1] + " from " + platform.get().displayName() + "...");
        current.uninstall().uninstall(platform.get(), args[1])
                .thenAccept(report -> current.reporter().deliver(sender, report));
    }

    @Override
    public List<String> complete(CommandSender sender, String[] args) {
        if (args.length == 1) {
            return Arguments.matching(Arguments.platformIds(), args[0]);
        }
        Optional<PlatformType> platform = PlatformType.fromId(args[0]);
        // Only file records are offered: reading central ones would make typing wait on the network.
        if (args.length != 2 || platform.isEmpty() || !(this.runtime.get().store() instanceof PackageStateStore files)) {
            return List.of();
        }
        try {
            return Arguments.matching(files.load(platform.get()).stream().map(InstalledPackage::projectId).toList(), args[1]);
        } catch (IllegalStateException e) {
            return List.of();
        }
    }
}
