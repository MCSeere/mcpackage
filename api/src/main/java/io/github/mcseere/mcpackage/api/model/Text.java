package io.github.mcseere.mcpackage.api.model;

/**
 * Null handling shared by the records in this package.
 */
final class Text {

    /**
     * Prevents instantiation: this class is a holder of static helpers.
     */
    private Text() {
    }

    /**
     * Turns null into an empty string.
     *
     * @param value The value; may be null.
     * @return The value, or empty when it was null.
     */
    static String orEmpty(String value) {
        return (value == null) ? "" : value;
    }
}
