package io.github.mcseere.mcpackage.common.state;

import io.github.mcseere.mcpackage.api.model.PlatformType;
import io.github.mcseere.mcpackage.api.model.PluginNote;

import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Turns a note into text and back. The text is for people and agents. A line such as {@code Version: 1.2} is read
 * without an AI, wherever it stands and however it is marked up; everything else in a note is left to the agent.
 */
final class NoteText {

    private static final Pattern LINE = Pattern.compile(
            "^[\\s*_>-]*(version|platform|project|jar|release|installed)[*_\\s]*:[*_\\s]*(.*?)[\\s`]*$",
            Pattern.CASE_INSENSITIVE | Pattern.MULTILINE);

    private NoteText() {
    }

    static String write(PluginNote note) {
        StringBuilder text = new StringBuilder("# ").append(note.name()).append("\n\n");
        line(text, "Version", note.version());
        line(text, "Platform", note.platform() == null ? "" : note.platform().id());
        line(text, "Project", note.project());
        line(text, "Jar", note.jar());
        line(text, "Release", note.release().equals(note.version()) ? "" : note.release());
        line(text, "Installed", note.installedAt());
        return text.toString();
    }

    static PluginNote read(String name, String text) {
        Map<String, String> found = new HashMap<>();
        Matcher lines = LINE.matcher(text);
        while (lines.find()) {
            found.putIfAbsent(lines.group(1).toLowerCase(Locale.ROOT), lines.group(2).replace("`", ""));
        }
        return new PluginNote(name, found.get("version"), PlatformType.fromId(found.get("platform")).orElse(null),
                found.get("project"), found.get("jar"), found.get("release"), found.get("installed"));
    }

    private static void line(StringBuilder text, String label, String value) {
        if (!value.isEmpty()) {
            text.append("- ").append(label).append(": ").append(value.replaceAll("\\R", " ")).append('\n');
        }
    }
}
