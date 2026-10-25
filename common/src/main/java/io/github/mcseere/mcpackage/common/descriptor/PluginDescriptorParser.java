package io.github.mcseere.mcpackage.common.descriptor;

import io.github.mcseere.mcpackage.api.model.DependencyKind;
import io.github.mcseere.mcpackage.api.model.PackageDependency;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Reads the dependencies a plugin descriptor declares.
 *
 * <p>Understands the two shapes a Bukkit-family plugin uses:</p>
 * <ul>
 *   <li>{@code plugin.yml}: {@code depend} (required) and {@code softdepend}
 *       (optional), each an inline {@code [A, B]} list, a block list or a single
 *       name;</li>
 *   <li>{@code paper-plugin.yml}: {@code dependencies.server.<Name>}, required
 *       unless {@code required: false}.</li>
 * </ul>
 *
 * <p>Only those keys are read, so a full YAML parser is not needed.</p>
 */
public final class PluginDescriptorParser {

    /**
     * Prevents instantiation: this class is a holder of a static parser.
     */
    private PluginDescriptorParser() {
    }

    /**
     * Parses a descriptor's text.
     *
     * @param text The {@code plugin.yml} or {@code paper-plugin.yml} contents.
     * @return The declared dependencies, required first; empty when none.
     */
    public static List<PackageDependency> parse(String text) {
        if (text == null || text.isBlank()) {
            return List.of();
        }
        List<String> lines = text.lines().map(PluginDescriptorParser::stripComment).toList();
        Map<String, DependencyKind> found = new LinkedHashMap<>();
        for (String name : topLevelList(lines, "depend")) {
            found.putIfAbsent(name, DependencyKind.REQUIRED);
        }
        paperServerDependencies(lines).forEach(found::putIfAbsent);
        for (String name : topLevelList(lines, "softdepend")) {
            found.putIfAbsent(name, DependencyKind.OPTIONAL);
        }
        List<PackageDependency> dependencies = new ArrayList<>(found.size());
        found.forEach((name, kind) -> dependencies.add(new PackageDependency(name, "", kind)));
        return List.copyOf(dependencies);
    }

    /**
     * Reads a top-level key whose value is a list of names.
     *
     * @param lines The descriptor's lines, comments stripped.
     * @param key   The key.
     * @return The names, in order.
     */
    private static List<String> topLevelList(List<String> lines, String key) {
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
     * Reads {@code dependencies.server} from a {@code paper-plugin.yml}.
     *
     * @param lines The descriptor's lines, comments stripped.
     * @return Each named dependency and whether it is required.
     */
    private static Map<String, DependencyKind> paperServerDependencies(List<String> lines) {
        Map<String, DependencyKind> found = new LinkedHashMap<>();
        int start = indexOfKey(lines, 0, lines.size(), 0, "dependencies");
        if (start < 0) {
            return found;
        }
        int end = blockEnd(lines, start, 0);
        int serverIndent = childIndent(lines, start, end);
        int server = indexOfKey(lines, start + 1, end, serverIndent, "server");
        if (server < 0) {
            return found;
        }
        int serverEnd = blockEnd(lines, server, serverIndent);
        int nameIndent = childIndent(lines, server, serverEnd);
        for (int i = server + 1; i < serverEnd; i++) {
            String line = lines.get(i);
            if (line.isBlank() || indent(line) != nameIndent || !line.strip().endsWith(":")) {
                continue;
            }
            String name = unquote(line.strip().substring(0, line.strip().length() - 1));
            int entryEnd = blockEnd(lines, i, nameIndent);
            boolean required = true;
            for (int j = i + 1; j < entryEnd; j++) {
                String property = lines.get(j).strip();
                if (property.startsWith("required:")) {
                    required = !"false".equalsIgnoreCase(property.substring("required:".length()).strip());
                }
            }
            if (!name.isEmpty()) {
                found.put(name, required ? DependencyKind.REQUIRED : DependencyKind.OPTIONAL);
            }
        }
        return found;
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
    private static int indexOfKey(List<String> lines, int from, int to, int indent, String key) {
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
    private static int blockEnd(List<String> lines, int keyLine, int keyIndent) {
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
    private static int childIndent(List<String> lines, int keyLine, int end) {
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
    private static List<String> inlineList(String value) {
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
    private static void addName(List<String> names, String raw) {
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
    private static String unquote(String value) {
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
    private static String stripComment(String line) {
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
    private static int indent(String line) {
        int count = 0;
        while (count < line.length() && line.charAt(count) == ' ') {
            count++;
        }
        return count;
    }
}
