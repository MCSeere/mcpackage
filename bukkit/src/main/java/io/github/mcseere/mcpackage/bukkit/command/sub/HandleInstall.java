package io.github.mcseere.mcpackage.bukkit.command.sub;

import io.github.mcseere.mcpackage.api.Permissions;
import io.github.mcseere.mcpackage.api.model.PlatformType;
import io.github.mcseere.mcpackage.bukkit.MCPackageRuntime;
import io.github.mcseere.mcpackage.bukkit.ServerPlugins;
import org.bukkit.ChatColor;
import org.bukkit.command.CommandSender;

import java.util.List;
import java.util.Optional;
import java.util.function.Supplier;

/**
 * {@code /package install <platform> <project> [version]}: installs one
 * package into the plugins folder and records it, in the background, then
 * reports to the sender and logs the run.
 */
public final class HandleInstall implements Subcommand {

    /**
     * The current runtime.
     */
    private final Supplier<MCPackageRuntime> runtime;

    /**
     * Builds the subcommand.
     *
     * @param runtime The current runtime.
     */
    public HandleInstall(Supplier<MCPackageRuntime> runtime) {
        this.runtime = runtime;
    }

    @Override
    public String name() {
        return "install";
    }

    @Override
    public String permission() {
        return Permissions.INSTALL;
    }

    @Override
    public String usage() {
        return "<platform> <project> [version]";
    }

    @Override
    public String description() {
        return "Install a plugin; it loads on the next restart.";
    }

    @Override
    public void run(CommandSender sender, String[] args) {
        Optional<PlatformType> platform = (args.length >= 2) ? PlatformType.fromId(args[0]) : Optional.empty();
        if (platform.isEmpty()) {
            sender.sendMessage(ChatColor.RED + "[MCPackage] Usage: /package install " + usage()
                    + " — platform is one of " + String.join(", ", Arguments.platformIds()) + ".");
            return;
        }
        String version = (args.length >= 3) ? args[2] : null;
        MCPackageRuntime current = this.runtime.get();
        sender.sendMessage(ChatColor.GRAY + "[MCPackage] Installing " + args[1] + " from " + platform.get().displayName() + "...");
        // No agent names a file here: one jar is taken as it is, the AI chooses between several, and the
        // install is recorded in the same step. An installed project is skipped before any request.
        current.install().install(platform.get(), args[1], version, null, true, ServerPlugins::isInstalled)
                .thenAccept(report -> current.reporter().deliver(sender, report));
    }

    @Override
    public List<String> complete(CommandSender sender, String[] args) {
        return (args.length == 1) ? Arguments.matching(Arguments.platformIds(), args[0]) : List.of();
    }
}
