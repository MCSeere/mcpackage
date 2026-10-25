package io.github.mcseere.mcpackage.common.json;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * A null-safe view of a parsed JSON value.
 *
 * <p>Navigating into a member or element that does not exist yields the missing
 * node rather than null, so a chain such as {@code node.get("a").get("b").text()}
 * never throws and reads as empty when any step is absent.</p>
 */
public final class JsonNode {

    /**
     * The node for a value that is absent or JSON null.
     */
    private static final JsonNode MISSING = new JsonNode(null);

    /**
     * The wrapped value.
     */
    private final Object value;

    /**
     * Wraps one value.
     *
     * @param value The value.
     */
    private JsonNode(Object value) {
        this.value = value;
    }

    /**
     * Wraps a value read by {@link Json}.
     *
     * @param value The value; may be null.
     * @return The node.
     */
    public static JsonNode of(Object value) {
        return (value == null) ? MISSING : (value instanceof JsonNode node) ? node : new JsonNode(value);
    }

    /**
     * Gets the wrapped value.
     *
     * @return The raw value; null when missing.
     */
    public Object raw() {
        return this.value;
    }

    /**
     * Reports whether the value is absent or JSON null.
     *
     * @return True when missing.
     */
    public boolean isMissing() {
        return this.value == null;
    }

    /**
     * Reports whether the value is an object.
     *
     * @return True for an object.
     */
    public boolean isObject() {
        return this.value instanceof Map<?, ?>;
    }

    /**
     * Reports whether the value is an array.
     *
     * @return True for an array.
     */
    public boolean isArray() {
        return this.value instanceof List<?>;
    }

    /**
     * Gets an object member.
     *
     * @param key The member name.
     * @return The member, or the missing node.
     */
    public JsonNode get(String key) {
        return (this.value instanceof Map<?, ?> map) ? of(map.get(key)) : MISSING;
    }

    /**
     * Gets an array element.
     *
     * @param index The index.
     * @return The element, or the missing node.
     */
    public JsonNode at(int index) {
        if (this.value instanceof List<?> list && index >= 0 && index < list.size()) {
            return of(list.get(index));
        }
        return MISSING;
    }

    /**
     * Gets the array elements.
     *
     * @return The elements; empty when this is not an array.
     */
    public List<JsonNode> elements() {
        if (!(this.value instanceof List<?> list)) {
            return List.of();
        }
        List<JsonNode> nodes = new ArrayList<>(list.size());
        for (Object element : list) {
            nodes.add(of(element));
        }
        return nodes;
    }

    /**
     * Gets the object's member names.
     *
     * @return The names in document order; empty when this is not an object.
     */
    public List<String> keys() {
        if (!(this.value instanceof Map<?, ?> map)) {
            return List.of();
        }
        List<String> keys = new ArrayList<>(map.size());
        for (Object key : map.keySet()) {
            keys.add(String.valueOf(key));
        }
        return keys;
    }

    /**
     * Reads the value as text.
     *
     * @return The text; empty when missing or not a scalar.
     */
    public String text() {
        if (this.value instanceof String s) {
            return s;
        }
        if (this.value instanceof Long l) {
            return Long.toString(l);
        }
        if (this.value instanceof Number || this.value instanceof Boolean) {
            return this.value.toString();
        }
        return "";
    }

    /**
     * Reads the value as a whole number.
     *
     * @param fallback What to return when the value is not a number.
     * @return The number, or the fallback.
     */
    public long asLong(long fallback) {
        if (this.value instanceof Number number) {
            return number.longValue();
        }
        if (this.value instanceof String s) {
            try {
                return Long.parseLong(s.strip());
            } catch (NumberFormatException e) {
                return fallback;
            }
        }
        return fallback;
    }

    /**
     * Reads the value as a boolean.
     *
     * @param fallback What to return when the value is not a boolean.
     * @return The boolean, or the fallback.
     */
    public boolean asBoolean(boolean fallback) {
        return (this.value instanceof Boolean b) ? b : fallback;
    }
}
