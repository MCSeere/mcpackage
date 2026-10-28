package io.github.mcseere.mcpackage.common.json;

import java.util.LinkedHashMap;
import java.util.List;

/**
 * Reads and writes JSON as plain Java values: the entry point that
 * {@link JsonReader} and {@link JsonWriter} sit behind.
 *
 * <p>An object reads as a {@link LinkedHashMap}, an array as a {@link List}, a
 * string as a {@link String}, a number as a {@link Long} when it is integral and
 * a {@link Double} otherwise, {@code true}/{@code false} as a {@link Boolean} and
 * {@code null} as null. {@link JsonNode} wraps the result for safe navigation.</p>
 */
public final class Json {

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
        if (text == null) {
            throw new IllegalArgumentException("JSON text is null");
        }
        return JsonNode.of(JsonReader.read(text));
    }

    /**
     * Writes a value as compact JSON.
     *
     * <p>Maps, collections, strings, numbers, booleans and null are written as
     * themselves; any other value is written as its {@code toString()}.</p>
     *
     * @param value The value.
     * @return The JSON text.
     */
    public static String write(Object value) {
        return JsonWriter.write(value, -1);
    }

    /**
     * Writes a value as indented JSON, for files people may read.
     *
     * @param value The value.
     * @return The JSON text, indented by two spaces.
     */
    public static String writePretty(Object value) {
        return JsonWriter.write(value, 2) + '\n';
    }
}
