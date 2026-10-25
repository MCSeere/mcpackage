package io.github.mcseere.mcpackage.common.json;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Reads and writes JSON as plain Java values.
 *
 * <p>An object reads as a {@link LinkedHashMap}, an array as a {@link List}, a
 * string as a {@link String}, a number as a {@link Long} when it is integral and
 * a {@link Double} otherwise, {@code true}/{@code false} as a {@link Boolean} and
 * {@code null} as null. {@link JsonNode} wraps the result for safe navigation.</p>
 */
public final class Json {

    /**
     * The text being read.
     */
    private final String text;

    /**
     * The read position.
     */
    private int pos;

    /**
     * Builds a reader over one text.
     *
     * @param text The JSON text.
     */
    private Json(String text) {
        this.text = text;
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
        Json reader = new Json(text);
        reader.skipWhitespace();
        Object value = reader.readValue();
        reader.skipWhitespace();
        if (reader.pos != text.length()) {
            throw reader.error("Unexpected trailing content");
        }
        return JsonNode.of(value);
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
        StringBuilder out = new StringBuilder();
        writeValue(out, value, -1, 0);
        return out.toString();
    }

    /**
     * Writes a value as indented JSON, for files people may read.
     *
     * @param value The value.
     * @return The JSON text, indented by two spaces.
     */
    public static String writePretty(Object value) {
        StringBuilder out = new StringBuilder();
        writeValue(out, value, 2, 0);
        return out.append('\n').toString();
    }

    // --- Reading. ---

    /**
     * Reads the value at the current position.
     *
     * @return The value.
     */
    private Object readValue() {
        if (this.pos >= this.text.length()) {
            throw error("Unexpected end of input");
        }
        char c = this.text.charAt(this.pos);
        return switch (c) {
            case '{' -> readObject();
            case '[' -> readArray();
            case '"' -> readString();
            case 't' -> readLiteral("true", Boolean.TRUE);
            case 'f' -> readLiteral("false", Boolean.FALSE);
            case 'n' -> readLiteral("null", null);
            default -> readNumber();
        };
    }

    /**
     * Reads an object.
     *
     * @return The object's members, in document order.
     */
    private Map<String, Object> readObject() {
        Map<String, Object> members = new LinkedHashMap<>();
        this.pos++;
        skipWhitespace();
        if (peek('}')) {
            this.pos++;
            return members;
        }
        while (true) {
            skipWhitespace();
            if (!peek('"')) {
                throw error("Expected a member name");
            }
            String key = readString();
            skipWhitespace();
            expect(':');
            skipWhitespace();
            members.put(key, readValue());
            skipWhitespace();
            if (peek(',')) {
                this.pos++;
            } else {
                expect('}');
                return members;
            }
        }
    }

    /**
     * Reads an array.
     *
     * @return The array's elements, in order.
     */
    private List<Object> readArray() {
        List<Object> elements = new ArrayList<>();
        this.pos++;
        skipWhitespace();
        if (peek(']')) {
            this.pos++;
            return elements;
        }
        while (true) {
            skipWhitespace();
            elements.add(readValue());
            skipWhitespace();
            if (peek(',')) {
                this.pos++;
            } else {
                expect(']');
                return elements;
            }
        }
    }

    /**
     * Reads a string, decoding its escapes.
     *
     * @return The string.
     */
    private String readString() {
        expect('"');
        StringBuilder out = new StringBuilder();
        while (this.pos < this.text.length()) {
            char c = this.text.charAt(this.pos++);
            if (c == '"') {
                return out.toString();
            }
            if (c != '\\') {
                out.append(c);
                continue;
            }
            if (this.pos >= this.text.length()) {
                break;
            }
            char escape = this.text.charAt(this.pos++);
            switch (escape) {
                case '"', '\\', '/' -> out.append(escape);
                case 'b' -> out.append('\b');
                case 'f' -> out.append('\f');
                case 'n' -> out.append('\n');
                case 'r' -> out.append('\r');
                case 't' -> out.append('\t');
                case 'u' -> {
                    if (this.pos + 4 > this.text.length()) {
                        throw error("Truncated unicode escape");
                    }
                    try {
                        out.append((char) Integer.parseInt(this.text.substring(this.pos, this.pos + 4), 16));
                    } catch (NumberFormatException e) {
                        throw error("Invalid unicode escape");
                    }
                    this.pos += 4;
                }
                default -> throw error("Invalid escape \\" + escape);
            }
        }
        throw error("Unterminated string");
    }

    /**
     * Reads a number.
     *
     * @return A {@link Long} when integral and in range, otherwise a {@link Double}.
     */
    private Object readNumber() {
        int start = this.pos;
        while (this.pos < this.text.length() && "+-0123456789.eE".indexOf(this.text.charAt(this.pos)) >= 0) {
            this.pos++;
        }
        String raw = this.text.substring(start, this.pos);
        if (raw.isEmpty()) {
            throw error("Unexpected character '" + this.text.charAt(start) + "'");
        }
        try {
            BigDecimal number = new BigDecimal(raw);
            if (raw.indexOf('.') < 0 && raw.indexOf('e') < 0 && raw.indexOf('E') < 0) {
                try {
                    return number.longValueExact();
                } catch (ArithmeticException e) {
                    return number.doubleValue();
                }
            }
            return number.doubleValue();
        } catch (NumberFormatException e) {
            throw error("Invalid number '" + raw + "'");
        }
    }

    /**
     * Reads a fixed literal.
     *
     * @param literal The literal text.
     * @param value   The value it stands for.
     * @return The value.
     */
    private Object readLiteral(String literal, Object value) {
        if (!this.text.startsWith(literal, this.pos)) {
            throw error("Expected '" + literal + "'");
        }
        this.pos += literal.length();
        return value;
    }

    /**
     * Skips whitespace.
     */
    private void skipWhitespace() {
        while (this.pos < this.text.length() && Character.isWhitespace(this.text.charAt(this.pos))) {
            this.pos++;
        }
    }

    /**
     * Reports whether the next character is the one given.
     *
     * @param c The character.
     * @return True when it is next.
     */
    private boolean peek(char c) {
        return this.pos < this.text.length() && this.text.charAt(this.pos) == c;
    }

    /**
     * Consumes the next character, which must be the one given.
     *
     * @param c The character.
     */
    private void expect(char c) {
        if (!peek(c)) {
            throw error("Expected '" + c + "'");
        }
        this.pos++;
    }

    /**
     * Builds a parse error naming the position.
     *
     * @param message What went wrong.
     * @return The error.
     */
    private IllegalArgumentException error(String message) {
        return new IllegalArgumentException(message + " at position " + this.pos);
    }

    // --- Writing. ---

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
