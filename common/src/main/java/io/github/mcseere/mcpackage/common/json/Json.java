package io.github.mcseere.mcpackage.common.json;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonParseException;
import com.google.gson.Strictness;
import com.google.gson.ToNumberPolicy;

/**
 * Reads and writes JSON as plain Java values.
 *
 * <p>An object reads as a {@link java.util.Map} in document order, an array as a
 * {@link java.util.List}, a string as a {@link String}, a number as a {@link Long}
 * when it is integral and a {@link Double} otherwise, {@code true}/{@code false} as
 * a {@link Boolean} and {@code null} as null. {@link JsonNode} wraps the result for
 * safe navigation.</p>
 */
public final class Json {

    /**
     * Compact output. The legacy strictness still reads raw line breaks inside a
     * string, which AI answers contain.
     */
    private static final Gson COMPACT = new GsonBuilder().setObjectToNumberStrategy(ToNumberPolicy.LONG_OR_DOUBLE)
            .setStrictness(Strictness.LEGACY_STRICT).serializeNulls().disableHtmlEscaping().create();

    /**
     * Indented output.
     */
    private static final Gson PRETTY = COMPACT.newBuilder().setPrettyPrinting().create();

    /**
     * Prevents instantiation: this class is a holder of static entry points.
     */
    private Json() {
    }

    /**
     * Parses a JSON text.
     *
     * @param text The JSON text.
     * @return The parsed value, wrapped for navigation.
     * @throws IllegalArgumentException When the text is not valid JSON.
     */
    public static JsonNode parse(String text) {
        if (text == null || text.isBlank()) {
            throw new IllegalArgumentException("JSON text is empty");
        }
        try {
            return JsonNode.of(COMPACT.fromJson(text, Object.class));
        } catch (JsonParseException e) {
            throw new IllegalArgumentException(e.getMessage(), e);
        }
    }

    /**
     * Writes maps, collections, strings, numbers, booleans and null as compact JSON.
     *
     * @param value The value.
     * @return The JSON text.
     */
    public static String write(Object value) {
        return COMPACT.toJson(value);
    }

    /**
     * Writes a value as indented JSON, for files people may read.
     *
     * @param value The value.
     * @return The JSON text, indented by two spaces.
     */
    public static String writePretty(Object value) {
        return PRETTY.toJson(value) + '\n';
    }
}
