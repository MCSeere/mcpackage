package io.github.mcseere.mcpackage.tools;

import io.github.mcseere.mcpackage.api.ProviderException;
import io.github.mcseere.mcpackage.api.ProviderException.Reason;

import java.util.Map;

/**
 * Reads the arguments an AI passed, tolerating the shapes models send.
 */
final class ToolArguments {

    /**
     * Prevents instantiation: this class is a holder of static readers.
     */
    private ToolArguments() {
    }

    /**
     * Reads a required text argument.
     *
     * @param arguments The arguments.
     * @param name      The argument name.
     * @return The stripped text.
     * @throws ProviderException When it is missing or blank.
     */
    static String required(Map<String, Object> arguments, String name) {
        String value = optional(arguments, name);
        if (value.isEmpty()) {
            throw new ProviderException(Reason.INVALID_INPUT, "The '" + name + "' argument is required.");
        }
        return value;
    }

    /**
     * Reads an optional text argument.
     *
     * @param arguments The arguments; may be null.
     * @param name      The argument name.
     * @return The stripped text, or empty when absent.
     */
    static String optional(Map<String, Object> arguments, String name) {
        Object value = (arguments == null) ? null : arguments.get(name);
        return (value == null) ? "" : value.toString().strip();
    }

    /**
     * Reads a whole-number argument, clamped to a range.
     *
     * @param arguments The arguments.
     * @param name      The argument name.
     * @param fallback  The value when absent or unreadable.
     * @param max       The largest value accepted.
     * @return A value between 1 and the maximum.
     */
    static int count(Map<String, Object> arguments, String name, int fallback, int max) {
        Object value = (arguments == null) ? null : arguments.get(name);
        int parsed = fallback;
        if (value instanceof Number number) {
            parsed = number.intValue();
        } else if (value != null) {
            try {
                parsed = (int) Double.parseDouble(value.toString().strip());
            } catch (NumberFormatException e) {
                parsed = fallback;
            }
        }
        return Math.max(1, Math.min(parsed, max));
    }
}
