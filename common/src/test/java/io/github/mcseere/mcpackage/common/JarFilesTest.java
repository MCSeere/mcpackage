package io.github.mcseere.mcpackage.common;

import io.github.mcseere.mcpackage.api.ProviderException;
import io.github.mcseere.mcpackage.common.provider.JarFiles;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class JarFilesTest {

    @Test
    void keepsNamesInsideTheDirectory() {
        assertEquals("evil.jar", JarFiles.safeName("../../evil.jar", "x"));
        assertEquals("Plugin_1.0.jar", JarFiles.safeName("Plugin 1.0", "x"));
        assertEquals("fallback-1.jar", JarFiles.safeName("..", "fallback-1"));
    }

    @Test
    void namesJarsWithoutTheirVersion() {
        assertEquals("MCAgents.jar", JarFiles.staticName(FakeTransport.jar("name: MCAgents\nversion: 6.8.1\n"),
                "MCAgents-6.8.1.jar", "mcagents"));
        assertEquals("Econ.jar", JarFiles.staticName("PK\u0003\u0004junk".getBytes(), "Econ-2.0.1.jar", "econ"));
        assertEquals("worldedit-bukkit.jar", JarFiles.stripVersion("worldedit-bukkit-7.3.0-SNAPSHOT.jar"));
        assertEquals("Chat.jar", JarFiles.stripVersion("Chat_v1.2.jar"));
        assertEquals("Plugin2.jar", JarFiles.stripVersion("Plugin2.jar"));
        assertEquals("1.0.jar", JarFiles.stripVersion("1.0.jar"));
    }

    @Test
    void writesOnlyJars(@TempDir Path dir) throws Exception {
        assertThrows(ProviderException.class, () -> JarFiles.write("<html>".getBytes(), dir, "a.jar"));
        Path written = JarFiles.write(FakeTransport.jar("name: A"), dir, "a.jar");
        assertTrue(Files.exists(written));
        assertEquals(dir.resolve("a.jar"), written);
    }
}
