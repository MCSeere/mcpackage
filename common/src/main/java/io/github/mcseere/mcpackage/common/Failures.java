package io.github.mcseere.mcpackage.common;

import io.github.mcseere.mcpackage.common.http.HttpErrors;

/**
 * Turns any failure into the one message worth showing.
 */
public final class Failures {

    /**
     * Prevents instantiation: this class is a holder of a static helper.
     */
    private Failures() {
    }

    /**
     * Reads the message of the failure that actually happened.
     *
     * @param failure The failure, possibly wrapped by a future.
     * @return Its message, or its class name when it has none.
     */
    public static String message(Throwable failure) {
        Throwable cause = HttpErrors.unwrap(failure);
        return (cause.getMessage() == null || cause.getMessage().isBlank())
                ? cause.getClass().getSimpleName() : cause.getMessage();
    }
}
