package io.github.mcseere.mcpackage.bukkit.update;

import io.github.mcseere.mcpackage.common.descriptor.JarDescriptorReader;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.net.URL;
import java.net.URLClassLoader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.logging.Logger;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Proves the swap moves staged jars in, replaces and removes the old copies,
 * and leaves everything else alone.
 */
class UpdateFolderSwapTest {

    private static final Logger LOGGER = Logger.getLogger("UpdateFolderSwapTest");

    private static byte[] jar(String pluginYml) throws IOException {
        try (ByteArrayOutputStream out = new ByteArrayOutputStream(); ZipOutputStream zip = new ZipOutputStream(out)) {
            zip.putNextEntry(new ZipEntry("plugin.yml"));
            zip.write(pluginYml.getBytes(StandardCharsets.UTF_8));
            zip.closeEntry();
            zip.finish();
            return out.toByteArray();
        }
    }

    @Test
    void movesStagedJarsInAndRemovesTheOldVersionedCopy(@TempDir Path root) throws IOException {
        Path plugins = Files.createDirectories(root.resolve("plugins"));
        Path update = Files.createDirectories(plugins.resolve("MCPackage/update"));
        Files.write(plugins.resolve("Econ-1.0.jar"), jar("name: Econ\nversion: 1.0\n"));
        Files.write(plugins.resolve("Chat.jar"), jar("name: Chat\nversion: 1.0\n"));
        Files.write(plugins.resolve("Other.jar"), jar("name: Other\nversion: 3\n"));
        Files.write(update.resolve("Econ.jar"), jar("name: Econ\nversion: 2.0\n"));
        Files.write(update.resolve("Chat.jar"), jar("name: Chat\nversion: 1.1\n"));
        Files.writeString(update.resolve(".mcpackage-1.part"), "partial");

        List<String> moved = UpdateFolderSwap.apply(update, plugins, LOGGER);

        assertEquals(2, moved.size());
        assertFalse(Files.exists(plugins.resolve("Econ-1.0.jar")), "the old versioned jar is removed");
        assertEquals("2.0", JarDescriptorReader.version(plugins.resolve("Econ.jar")).orElseThrow());
        assertEquals("1.1", JarDescriptorReader.version(plugins.resolve("Chat.jar")).orElseThrow());
        assertTrue(Files.exists(plugins.resolve("Other.jar")));
        assertFalse(Files.exists(update.resolve("Econ.jar")));
        assertFalse(Files.exists(update.resolve("Chat.jar")));
        assertTrue(Files.exists(update.resolve(".mcpackage-1.part")), "a partial download is not a jar");
    }

    @Test
    void doesNothingWithoutAnUpdateFolder(@TempDir Path root) {
        assertTrue(UpdateFolderSwap.apply(root.resolve("missing"), root, LOGGER).isEmpty());
    }

    @Test
    void deletesTheMarkedJarsAndTheirMarkers(@TempDir Path root) throws IOException {
        Path plugins = Files.createDirectories(root.resolve("plugins"));
        Path uninstall = Files.createDirectories(plugins.resolve("MCPackage/uninstall"));
        Files.write(plugins.resolve("Econ.jar"), jar("name: Econ\n"));
        Files.write(plugins.resolve("Keep.jar"), jar("name: Keep\n"));
        Files.writeString(uninstall.resolve("Econ.jar"), "Econ.jar");
        Files.writeString(uninstall.resolve("Gone.jar"), "Gone.jar");

        List<String> removed = UpdateFolderSwap.removeUninstalled(uninstall, plugins, LOGGER);

        assertEquals(List.of("Econ.jar"), removed);
        assertFalse(Files.exists(plugins.resolve("Econ.jar")));
        assertTrue(Files.exists(plugins.resolve("Keep.jar")));
        try (var left = Files.list(uninstall)) {
            assertEquals(0, left.count());
        }
        assertTrue(UpdateFolderSwap.removeUninstalled(root.resolve("missing"), plugins, LOGGER).isEmpty());
    }

    @Test
    void appliesUpdatesAfterThePluginsClassLoaderIsClosed(@TempDir Path root) throws Exception {
        Path plugins = Files.createDirectories(root.resolve("plugins"));
        Path update = Files.createDirectories(plugins.resolve("MCPackage/update"));
        Path own = Files.write(plugins.resolve("MCPackage-1.0.jar"), jar("name: MCPackage\nversion: 1.0\n"));

        URL[] classes = {UpdateFolderSwap.class.getProtectionDomain().getCodeSource().getLocation(),
                JarDescriptorReader.class.getProtectionDomain().getCodeSource().getLocation()};
        Class<?> swap;
        try (URLClassLoader loader = new URLClassLoader(classes, ClassLoader.getPlatformClassLoader())) {
            swap = loader.loadClass(UpdateFolderSwap.class.getName());
            swap.getMethod("preload", Path.class).invoke(null, own);
        }
        Files.write(update.resolve("MCPackage.jar"), jar("name: MCPackage\nversion: 2.0\n"));

        swap.getMethod("apply", Path.class, Path.class, Logger.class).invoke(null, update, plugins, LOGGER);

        assertFalse(Files.exists(own), "the running version's jar is removed");
        assertEquals("2.0", JarDescriptorReader.version(plugins.resolve("MCPackage.jar")).orElseThrow());
    }
}
