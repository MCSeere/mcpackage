package io.github.mcseere.mcpackage.bukkit;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * Lives here because this module's classpath holds Paper's classes, through the Folia API.
 */
class PaperServerTypeTest {

    @Test
    void recognizesPaper() {
        assertEquals("Paper", ServerType.name(false));
    }
}
