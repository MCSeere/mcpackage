package io.github.mcseere.mcpackage.bukkit.command.sub;

import io.github.mcseere.mcpackage.api.model.PlatformType;

import java.util.Arrays;
import java.util.List;
import java.util.Locale;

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
