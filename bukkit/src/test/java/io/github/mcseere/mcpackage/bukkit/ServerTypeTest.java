package io.github.mcseere.mcpackage.bukkit;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class ServerTypeTest {

    @Test
    void namesFoliaAndSpigot() {
        assertEquals("Folia", ServerType.name(true));
        assertEquals("Spigot", ServerType.name(false, ClassLoader.getPlatformClassLoader()));
    }

    @Test
    void recognizesPaper() {
        assertEquals("Paper", ServerType.name(false), "the stand-in for Paper's class is on this classpath");
    }
}
