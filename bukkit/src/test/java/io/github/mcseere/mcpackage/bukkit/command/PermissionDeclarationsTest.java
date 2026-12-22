package io.github.mcseere.mcpackage.bukkit.command;

import io.github.mcseere.mcpackage.api.Permissions;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.InvalidConfigurationException;
import org.bukkit.configuration.file.YamlConfiguration;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.lang.reflect.Field;
import java.lang.reflect.Modifier;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Proves every node MCPackage checks is declared, with a description and an
 * {@code op} default, in {@code plugin.yml}, that the wildcard
 * lists every node, and that the command itself declares its node.
 */
class PermissionDeclarationsTest {

    /**
     * Reads every node constant in {@link Permissions}, the wildcard excluded.
     *
     * @return The nodes.
     * @throws IllegalAccessException Never: the fields are public.
     */
    private static List<String> nodes() throws IllegalAccessException {
        List<String> nodes = new ArrayList<>();
        for (Field field : Permissions.class.getFields()) {
            if (Modifier.isStatic(field.getModifiers()) && field.getType() == String.class
                    && !field.getName().equals("PREFIX") && !field.getName().equals("ALL")) {
                nodes.add((String) field.get(null));
            }
        }
        return nodes;
    }

    @Test
    void everyNodeIsDeclared() throws IOException, InvalidConfigurationException, IllegalAccessException {
        YamlConfiguration yaml = new YamlConfiguration();
        // Node names hold dots, so paths are split on '/' instead.
        yaml.options().pathSeparator('/');
        yaml.loadFromString(Files.readString(Path.of("..", "platforms", "engine", "src", "main", "resources", "plugin.yml")));

        assertEquals(Permissions.COMMAND, yaml.getString("commands/mcpackage/permission"));
        ConfigurationSection wildcard = yaml.getConfigurationSection("permissions/" + Permissions.ALL + "/children");
        assertNotNull(wildcard, "the wildcard lists no children");
        for (String node : nodes()) {
            ConfigurationSection section = yaml.getConfigurationSection("permissions/" + node);
            assertNotNull(section, "plugin.yml does not declare " + node);
            assertFalse(section.getString("description", "").isBlank(), node + " has no description");
            assertEquals("op", section.getString("default"), node + " must default to op");
            assertTrue(wildcard.getBoolean(node), "the wildcard lacks " + node);
            if (!node.equals(Permissions.COMMAND)) {
                assertTrue(section.getBoolean("children/" + Permissions.COMMAND), node + " must grant " + Permissions.COMMAND);
            }
        }
    }
}
