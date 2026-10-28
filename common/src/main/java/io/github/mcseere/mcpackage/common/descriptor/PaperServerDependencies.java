package io.github.mcseere.mcpackage.common.descriptor;

import io.github.mcseere.mcpackage.api.model.DependencyKind;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Reads {@code dependencies.server} from a {@code paper-plugin.yml}: each
 * named dependency is required unless it says {@code required: false}.
 */
final class PaperServerDependencies {

    /**
     * Prevents instantiation: this class is a holder of a static reader.
     */
    private PaperServerDependencies() {
    }

    /**
     * Reads {@code dependencies.server} from a {@code paper-plugin.yml}.
     *
     * @param lines The descriptor's lines, comments stripped.
     * @return Each named dependency and whether it is required.
     */
    static Map<String, DependencyKind> read(List<String> lines) {
        Map<String, DependencyKind> found = new LinkedHashMap<>();
        int start = YamlLines.indexOfKey(lines, 0, lines.size(), 0, "dependencies");
        if (start < 0) {
            return found;
        }
        int end = YamlLines.blockEnd(lines, start, 0);
        int serverIndent = YamlLines.childIndent(lines, start, end);
        int server = YamlLines.indexOfKey(lines, start + 1, end, serverIndent, "server");
        if (server < 0) {
            return found;
        }
        int serverEnd = YamlLines.blockEnd(lines, server, serverIndent);
        int nameIndent = YamlLines.childIndent(lines, server, serverEnd);
        for (int i = server + 1; i < serverEnd; i++) {
            String line = lines.get(i);
            if (line.isBlank() || YamlLines.indent(line) != nameIndent || !line.strip().endsWith(":")) {
                continue;
            }
            String name = YamlLines.unquote(line.strip().substring(0, line.strip().length() - 1));
            int entryEnd = YamlLines.blockEnd(lines, i, nameIndent);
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
}
