package io.github.mcseere.mcpackage.tools;

import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * Locks what an AI and MCAgents see of each tool: its name, permission node,
 * categories, description and argument schema, in registration order.
 */
class ToolContractTest {

    @Test
    void everyToolKeepsItsContract() throws IOException {
        String actual = PackageTools.all(null, null).stream()
                .map(tool -> String.join("\n", tool.getName(), tool.getPermission(), tool.getCategories().toString(),
                        tool.getDescription(), tool.getParametersJsonSchema()) + "\n")
                .collect(Collectors.joining("\n"));
        try (InputStream expected = getClass().getResourceAsStream("/tool-contract.txt")) {
            assertEquals(new String(expected.readAllBytes(), StandardCharsets.UTF_8), actual);
        }
    }
}
