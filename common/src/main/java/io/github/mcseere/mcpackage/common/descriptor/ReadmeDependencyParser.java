package io.github.mcseere.mcpackage.common.descriptor;

import io.github.mcseere.mcpackage.api.model.DependencyKind;
import io.github.mcseere.mcpackage.api.model.PackageDependency;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Reads dependencies from a README, as a last resort when a repository ships no
 * descriptor.
 *
 * <p>It looks for a Markdown heading that mentions dependencies or requirements
 * and reads the bullet list under it. A bullet that says "optional" or "soft" is
 * optional; every other one is required. Link syntax is reduced to its text.</p>
 */
public final class ReadmeDependencyParser {

    /**
     * A Markdown heading line.
     */
    private static final Pattern HEADING = Pattern.compile("^#{1,6}\\s+(.+)$");

    /**
     * A Markdown bullet line.
     */
    private static final Pattern BULLET = Pattern.compile("^\\s*[-*+]\\s+(.+)$");

    /**
     * A Markdown link, whose text is kept.
     */
    private static final Pattern LINK = Pattern.compile("\\[([^\\]]+)]\\([^)]*\\)");

    /**
     * Prevents instantiation: this class is a holder of a static parser.
     */
    private ReadmeDependencyParser() {
    }

    /**
     * Parses a README's text.
     *
     * @param text The README contents.
     * @return The listed dependencies; empty when no such section exists.
     */
    public static List<PackageDependency> parse(String text) {
        if (text == null || text.isBlank()) {
            return List.of();
        }
        List<PackageDependency> found = new ArrayList<>();
        boolean inSection = false;
        for (String line : text.lines().toList()) {
            Matcher heading = HEADING.matcher(line.strip());
            if (heading.matches()) {
                String title = heading.group(1).toLowerCase(Locale.ROOT);
                inSection = title.contains("depend") || title.contains("requirement");
                continue;
            }
            if (!inSection) {
                continue;
            }
            Matcher bullet = BULLET.matcher(line);
            if (bullet.matches()) {
                add(found, bullet.group(1));
            }
        }
        return List.copyOf(found);
    }

    /**
     * Adds one bullet as a dependency.
     *
     * @param found The dependencies so far.
     * @param raw   The bullet text.
     */
    private static void add(List<PackageDependency> found, String raw) {
        String text = LINK.matcher(raw).replaceAll("$1").replace("**", "").replace("`", "").strip();
        String lower = text.toLowerCase(Locale.ROOT);
        DependencyKind kind = (lower.contains("optional") || lower.contains("soft"))
                ? DependencyKind.OPTIONAL : DependencyKind.REQUIRED;
        // Keep the name, dropping a trailing explanation such as " - for economy".
        String name = text.split("\\s+[-–:(]\\s*|\\s+\\(", 2)[0].strip();
        if (!name.isEmpty() && found.stream().noneMatch(d -> d.name().equalsIgnoreCase(name))) {
            found.add(new PackageDependency(name, "", kind));
        }
    }
}
