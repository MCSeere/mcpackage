package io.github.mcseere.mcpackage.common.descriptor;

import java.util.ArrayList;
import java.util.List;

/**
 * The small slice of YAML a plugin descriptor needs: indentation, blocks,
 * keys, name lists, quotes and comments, read line by line so a full YAML
 * parser is not needed.
 */
final class YamlLines {

    /**
     * Prevents instantiation: this class is a holder of static helpers.
     */
    private YamlLines() {
    }

    /**
     * Reads a top-level key whose value is a list of names.
     *
     * @param lines The descriptor's lines, comments stripped.
     * @param key   The key.
     * @return The names, in order.
     */
    static List<String> topLevelList(List<String> lines, String key) {
        for (int i = 0; i < lines.size(); i++) {
            String line = lines.get(i);
            if (indent(line) != 0 || !line.startsWith(key + ":")) {
                continue;
            }
            String value = line.substring(key.length() + 1).strip();
            if (!value.isEmpty()) {
                return inlineList(value);
            }
            List<String> names = new ArrayList<>();
            for (int j = i + 1; j < lines.size(); j++) {
                String item = lines.get(j);
                if (item.isBlank()) {
                    continue;
                }
                String trimmed = item.strip();
                if (!trimmed.startsWith("-")) {
                    break;
                }
                addName(names, trimmed.substring(1));
            }
            return names;
        }
        return List.of();
    }

    /**
     * Finds a key at a given indentation within a range.
     *
     * @param lines  The lines.
     * @param from   The first line to look at.
     * @param to     One past the last line to look at.
     * @param indent The indentation the key must sit at.
     * @param key    The key.
     * @return The key's line index, or {@code -1}.
     */
    /**
     * Reads a top-level scalar such as {@code version: 1.2.3}.
     *
     * @param lines The descriptor's lines, comments stripped.
     * @param key   The key.
     * @return The unquoted value, or empty when the key is absent, blank or not a scalar.
     */
    static String topLevelScalar(List<String> lines, String key) {
        for (String line : lines) {
            if (indent(line) != 0 || !line.startsWith(key + ":")) {
                continue;
            }
            String value = unquote(line.substring(key.length() + 1).strip());
            return (value.startsWith("[") || value.startsWith("{") || value.startsWith("|") || value.startsWith(">"))
                    ? "" : value;
        }
        return "";
    }

    static int indexOfKey(List<String> lines, int from, int to, int indent, String key) {
        for (int i = from; i < to; i++) {
            String line = lines.get(i);
            if (!line.isBlank() && indent(line) == indent && line.strip().equals(key + ":")) {
                return i;
            }
        }
        return -1;
    }

    /**
     * Finds where the block opened by a key ends.
     *
     * @param lines     The lines.
     * @param keyLine   The key's line index.
     * @param keyIndent The key's indentation.
     * @return One past the block's last line.
     */
    static int blockEnd(List<String> lines, int keyLine, int keyIndent) {
        for (int i = keyLine + 1; i < lines.size(); i++) {
            String line = lines.get(i);
            if (!line.isBlank() && indent(line) <= keyIndent) {
                return i;
            }
        }
        return lines.size();
    }

    /**
     * Finds the indentation of a block's first child.
     *
     * @param lines   The lines.
     * @param keyLine The block's key line index.
     * @param end     One past the block's last line.
     * @return The child indentation, or {@code -1} for an empty block.
     */
    static int childIndent(List<String> lines, int keyLine, int end) {
        for (int i = keyLine + 1; i < end; i++) {
            if (!lines.get(i).isBlank()) {
                return indent(lines.get(i));
            }
        }
        return -1;
    }

    /**
     * Splits an inline value: {@code [A, B]}, or a single name.
     *
     * @param value The value text.
     * @return The names.
     */
    static List<String> inlineList(String value) {
        String body = value;
        if (body.startsWith("[") && body.endsWith("]")) {
            body = body.substring(1, body.length() - 1);
        }
        List<String> names = new ArrayList<>();
        for (String part : body.split(",")) {
            addName(names, part);
        }
        return names;
    }

    /**
     * Adds one cleaned name, skipping blanks.
     *
     * @param names The names so far.
     * @param raw   The raw name text.
     */
    static void addName(List<String> names, String raw) {
        String name = unquote(raw.strip());
        if (!name.isEmpty() && !names.contains(name)) {
            names.add(name);
        }
    }

    /**
     * Removes surrounding quotes.
     *
     * @param value The value.
     * @return The value without quotes.
     */
    static String unquote(String value) {
        String v = value.strip();
        if (v.length() >= 2 && (v.startsWith("\"") && v.endsWith("\"") || v.startsWith("'") && v.endsWith("'"))) {
            return v.substring(1, v.length() - 1).strip();
        }
        return v;
    }

    /**
     * Drops a trailing {@code #} comment that is not inside quotes.
     *
     * @param line The line.
     * @return The line without its comment.
     */
    static String stripComment(String line) {
        boolean single = false;
        boolean dbl = false;
        for (int i = 0; i < line.length(); i++) {
            char c = line.charAt(i);
            if (c == '\'' && !dbl) {
                single = !single;
            } else if (c == '"' && !single) {
                dbl = !dbl;
            } else if (c == '#' && !single && !dbl && (i == 0 || Character.isWhitespace(line.charAt(i - 1)))) {
                return line.substring(0, i).stripTrailing();
            }
        }
        return line.stripTrailing();
    }

    /**
     * Counts a line's leading spaces.
     *
     * @param line The line.
     * @return The indentation.
     */
    static int indent(String line) {
        int count = 0;
        while (count < line.length() && line.charAt(count) == ' ') {
            count++;
        }
        return count;
    }
}
