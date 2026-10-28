package io.github.mcseere.mcpackage.common.json;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Parses one JSON text into plain Java values, for {@link Json#parse(String)}.
 *
 * <p>An object reads as a {@link LinkedHashMap}, an array as a {@link List}, a
 * string as a {@link String}, a number as a {@link Long} when it is integral and
 * a {@link Double} otherwise, {@code true}/{@code false} as a {@link Boolean} and
 * {@code null} as null.</p>
 */
final class JsonReader {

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
    private JsonReader(String text) {
        this.text = text;
    }

    /**
     * Reads a whole JSON text, which must hold exactly one value.
     *
     * @param text The JSON text, not null.
     * @return The value.
     * @throws IllegalArgumentException When the text is not valid JSON.
     */
    static Object read(String text) {
        JsonReader reader = new JsonReader(text);
        reader.skipWhitespace();
        Object value = reader.readValue();
        reader.skipWhitespace();
        if (reader.pos != text.length()) {
            throw reader.error("Unexpected trailing content");
        }
        return value;
    }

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
}
