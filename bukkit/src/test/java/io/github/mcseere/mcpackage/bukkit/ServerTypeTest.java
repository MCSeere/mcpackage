package io.github.mcseere.mcpackage.bukkit;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class ServerTypeTest {

    @Test
    void namesFoliaAndSpigot() {
        assertEquals("Folia", ServerType.name(true));
        assertEquals("Spigot", ServerType.name(false), "only the Spigot API is on this classpath");
    }
}
