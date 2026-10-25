package io.github.mcseere.mcpackage.bukkit.command.sub;

import io.github.mcseere.mcpackage.api.Permissions;
import io.github.mcseere.mcpackage.api.model.PlatformType;
import io.github.mcseere.mcpackage.bukkit.MCPackageRuntime;
import org.bukkit.ChatColor;
import org.bukkit.command.CommandSender;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.function.Supplier;

/**
 * {@code /package search [platform] <query>}: searches every enabled platform,
 * or one, in the background, then reports to the sender and logs the run.
 *
 * <p>SpigotMC searches by numeric author id only, so a cross-platform search
 * asks it only when the query is a number.</p>
 */
public final class HandleSearch implements Subcommand {

    /**
     * The current runtime.
     */
    private final Supplier<MCPackageRuntime> runtime;

    /**
     * Builds the subcommand.
     *
     * @param runtime The current runtime.
     */
    public HandleSearch(Supplier<MCPackageRuntime> runtime) {
        this.runtime = runtime;
    }

    @Override
    public String name() {
        return "search";
    }

    @Override
    public String permission() {
        return Permissions.SEARCH;
    }

    @Override
    public String usage() {
        return "[platform] <query>";
    }

    @Override
    public String description() {
        return "Search the platforms for plugins.";
    }

    @Override
    public void run(CommandSender sender, String[] args) {
        Optional<PlatformType> only = (args.length > 1) ? PlatformType.fromId(args[0]) : Optional.empty();
        String query = Arguments.join(args, only.isPresent() ? 1 : 0);
        if (query.isEmpty()) {
            sender.sendMessage(ChatColor.RED + "[MCPackage] Usage: /package search " + usage());
            return;
        }
        MCPackageRuntime current = this.runtime.get();
        List<PlatformType> platforms = new ArrayList<>();
        if (only.isPresent()) {
            platforms.add(only.get());
        } else {
            for (PlatformType platform : current.registry().platforms()) {
                if (platform != PlatformType.SPIGOTMC || query.matches("\\d+")) {
                    platforms.add(platform);
                }
            }
        }
        sender.sendMessage(ChatColor.GRAY + "[MCPackage] Searching " + platforms.size() + " platform(s) for '" + query + "'...");
        current.search().search(query, current.config().searchLimit(), platforms)
                .thenAccept(report -> current.reporter().deliver(sender, report));
    }

    @Override
    public List<String> complete(CommandSender sender, String[] args) {
        return (args.length == 1) ? Arguments.matching(Arguments.platformIds(), args[0]) : List.of();
    }
}
