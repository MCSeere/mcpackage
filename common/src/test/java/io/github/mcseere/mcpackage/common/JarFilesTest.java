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
    void writesOnlyJars(@TempDir Path dir) throws Exception {
        assertThrows(ProviderException.class, () -> JarFiles.write("<html>".getBytes(), dir, "a.jar"));
        Path written = JarFiles.write(FakeTransport.jar("name: A"), dir, "a.jar");
        assertTrue(Files.exists(written));
        assertEquals(dir.resolve("a.jar"), written);
    }
}
