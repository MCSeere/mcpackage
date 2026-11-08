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
 * <p>Only those keys are read, through {@link YamlLines}, so a full YAML
 * parser is not needed.</p>
 */
public final class PluginDescriptorParser {

    /**
     * Prevents instantiation: this class is a holder of a static parser.
     */
    private PluginDescriptorParser() {
    }

    /**
     * Reads the plugin's name, the scalar {@code name:} key.
     *
     * @param text The descriptor's text.
     * @return The name, or empty when the descriptor declares none.
     */
    public static String name(String text) {
        return scalar(text, "name");
    }

    /**
     * Reads the plugin's version, the scalar {@code version:} key.
     *
     * @param text The descriptor's text.
     * @return The version, or empty when the descriptor declares none.
     */
    public static String version(String text) {
        return scalar(text, "version");
    }

    /**
     * Reads one top-level scalar key.
     *
     * @param text The descriptor's text.
     * @param key  The key.
     * @return The value, or empty.
     */
    private static String scalar(String text, String key) {
        if (text == null || text.isBlank()) {
            return "";
        }
        return YamlLines.topLevelScalar(text.lines().map(YamlLines::stripComment).toList(), key);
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
        List<String> lines = text.lines().map(YamlLines::stripComment).toList();
        Map<String, DependencyKind> found = new LinkedHashMap<>();
        for (String name : YamlLines.topLevelList(lines, "depend")) {
            found.putIfAbsent(name, DependencyKind.REQUIRED);
        }
        PaperServerDependencies.read(lines).forEach(found::putIfAbsent);
        for (String name : YamlLines.topLevelList(lines, "softdepend")) {
            found.putIfAbsent(name, DependencyKind.OPTIONAL);
        }
        List<PackageDependency> dependencies = new ArrayList<>(found.size());
        found.forEach((name, kind) -> dependencies.add(new PackageDependency(name, "", kind)));
        return List.copyOf(dependencies);
    }
}
