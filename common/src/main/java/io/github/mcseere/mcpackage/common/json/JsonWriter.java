package io.github.mcseere.mcpackage.common.json;

import java.util.Collection;
import java.util.Map;

/**
 * Writes plain Java values as JSON, compact or indented, for
 * {@link Json#write(Object)} and {@link Json#writePretty(Object)}.
 *
 * <p>Maps, collections, strings, numbers, booleans and null are written as
 * themselves; a {@link JsonNode} as the value it wraps; any other value as its
 * {@code toString()}.</p>
 */
final class JsonWriter {

    /**
     * Prevents instantiation: this class is a holder of static writers.
     */
    private JsonWriter() {
    }

    /**
     * Writes a value.
     *
     * @param value  The value.
     * @param indent Spaces per level, or {@code -1} for compact output.
     * @return The JSON text.
     */
    static String write(Object value, int indent) {
        StringBuilder out = new StringBuilder();
        writeValue(out, value, indent, 0);
        return out.toString();
    }

    /**
     * Writes one value.
     *
     * @param out    The output.
     * @param value  The value.
     * @param indent Spaces per level, or {@code -1} for compact output.
     * @param depth  The current nesting depth.
     */
    private static void writeValue(StringBuilder out, Object value, int indent, int depth) {
        if (value == null) {
            out.append("null");
        } else if (value instanceof JsonNode node) {
            writeValue(out, node.raw(), indent, depth);
        } else if (value instanceof Map<?, ?> map) {
            writeObject(out, map, indent, depth);
        } else if (value instanceof Collection<?> list) {
            writeArray(out, list, indent, depth);
        } else if (value instanceof Number || value instanceof Boolean) {
            out.append(value);
        } else {
            writeString(out, value.toString());
        }
    }

    /**
     * Writes an object.
     *
     * @param out    The output.
     * @param map    The members.
     * @param indent Spaces per level, or {@code -1} for compact output.
     * @param depth  The current nesting depth.
     */
    private static void writeObject(StringBuilder out, Map<?, ?> map, int indent, int depth) {
        out.append('{');
        boolean first = true;
        for (Map.Entry<?, ?> entry : map.entrySet()) {
            out.append(first ? "" : ",");
            newline(out, indent, depth + 1);
            writeString(out, String.valueOf(entry.getKey()));
            out.append(indent < 0 ? ":" : ": ");
            writeValue(out, entry.getValue(), indent, depth + 1);
            first = false;
        }
        if (!first) {
            newline(out, indent, depth);
        }
        out.append('}');
    }

    /**
     * Writes an array.
     *
     * @param out    The output.
     * @param list   The elements.
     * @param indent Spaces per level, or {@code -1} for compact output.
     * @param depth  The current nesting depth.
     */
    private static void writeArray(StringBuilder out, Collection<?> list, int indent, int depth) {
        out.append('[');
        boolean first = true;
        for (Object element : list) {
            out.append(first ? "" : ",");
            newline(out, indent, depth + 1);
            writeValue(out, element, indent, depth + 1);
            first = false;
        }
        if (!first) {
            newline(out, indent, depth);
        }
        out.append(']');
    }

    /**
     * Starts a new indented line, when writing indented output.
     *
     * @param out    The output.
     * @param indent Spaces per level, or {@code -1} for compact output.
     * @param depth  The nesting depth of the next line.
     */
    private static void newline(StringBuilder out, int indent, int depth) {
        if (indent >= 0) {
            out.append('\n').append(" ".repeat(indent * depth));
        }
    }

    /**
     * Writes a string with JSON escapes.
     *
     * @param out   The output.
     * @param value The string.
     */
    private static void writeString(StringBuilder out, String value) {
        out.append('"');
        for (int i = 0; i < value.length(); i++) {
            char c = value.charAt(i);
            switch (c) {
                case '"' -> out.append("\\\"");
                case '\\' -> out.append("\\\\");
                case '\n' -> out.append("\\n");
                case '\r' -> out.append("\\r");
                case '\t' -> out.append("\\t");
                case '\b' -> out.append("\\b");
                case '\f' -> out.append("\\f");
                default -> {
                    if (c < 0x20) {
                        out.append(String.format("\\u%04x", (int) c));
                    } else {
                        out.append(c);
                    }
                }
            }
        }
        out.append('"');
    }
}
