package io.github.mcseere.mcpackage.bukkit.command.sub;

import io.github.mcseere.mcpackage.api.model.PlatformType;
import org.bukkit.ChatColor;
import org.bukkit.command.CommandSender;

import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.Optional;

/**
 * Argument helpers the subcommands share.
 */
final class Arguments {

    /**
     * Prevents instantiation: this class is a holder of static helpers.
     */
    private Arguments() {
    }

    /**
     * Lists the platform ids, for tab completion.
     *
     * @return The ids.
     */
    static List<String> platformIds() {
        return Arrays.stream(PlatformType.values()).map(PlatformType::id).toList();
    }

    /**
     * Reads the platform of a {@code <platform> <project>} subcommand, and tells
     * the sender the usage when it is missing.
     *
     * @param sender     The sender.
     * @param subcommand The subcommand.
     * @param args       Its arguments.
     * @return The platform, empty when an argument is missing or the platform is unknown.
     */
    static Optional<PlatformType> platform(CommandSender sender, Subcommand subcommand, String[] args) {
        Optional<PlatformType> platform = (args.length >= 2) ? PlatformType.fromId(args[0]) : Optional.empty();
        if (platform.isEmpty()) {
            sender.sendMessage(ChatColor.RED + "[MCPackage] Usage: /package " + subcommand.name() + " " + subcommand.usage()
                    + " — platform is one of " + String.join(", ", platformIds()) + ".");
        }
        return platform;
    }

    /**
     * Keeps the suggestions starting with what has been typed.
     *
     * @param options The suggestions.
     * @param typed   The partial argument.
     * @return The matching suggestions.
     */
    static List<String> matching(List<String> options, String typed) {
        String prefix = typed.toLowerCase(Locale.ROOT);
        return options.stream().filter(o -> o.toLowerCase(Locale.ROOT).startsWith(prefix)).toList();
    }

    /**
     * Joins arguments into one text.
     *
     * @param args The arguments.
     * @param from The first index to join.
     * @return The joined text.
     */
    static String join(String[] args, int from) {
        return String.join(" ", Arrays.copyOfRange(args, from, args.length)).strip();
    }
}
