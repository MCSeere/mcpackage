package io.github.mcseere.mcpackage.bukkit.command;

import io.github.mcseere.mcpackage.bukkit.command.sub.Subcommand;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.jetbrains.annotations.NotNull;

import java.util.Arrays;
import java.util.List;
import java.util.Locale;

/**
 * Completes {@code /mcpackage}, offering only what the sender may run.
 */
public final class PackageTabCompleter implements TabCompleter {

    /**
     * The command whose subcommands are completed.
     */
    private final PackageCommand command;

    /**
     * Builds the completer.
     *
     * @param command The command whose subcommands are completed.
     */
    public PackageTabCompleter(PackageCommand command) {
        this.command = command;
    }

    @Override
    public List<String> onTabComplete(@NotNull CommandSender sender, @NotNull Command cmd, @NotNull String label, @NotNull String[] args) {
        if (args.length == 1) {
            String prefix = args[0].toLowerCase(Locale.ROOT);
            return this.command.subcommands().stream()
                    .filter(s -> sender.hasPermission(s.permission()) && s.name().startsWith(prefix))
                    .map(Subcommand::name)
                    .toList();
        }
        return this.command.find(args[0])
                .filter(s -> sender.hasPermission(s.permission()))
                .map(s -> s.complete(sender, Arrays.copyOfRange(args, 1, args.length)))
                .orElse(List.of());
    }
}
