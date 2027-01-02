package io.github.mcseere.mcpackage.common.service;

import io.github.mcengine.mclibs.common.disk.PluginFolder;
import io.github.mcseere.mcpackage.api.model.PlatformType;
import io.github.mcseere.mcpackage.api.model.PluginNote;
import io.github.mcseere.mcpackage.common.FakeTransport;
import io.github.mcseere.mcpackage.common.state.VersionNotes;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class BuiltInPluginsTest {

    @TempDir
    Path root;

    @Test
    void writesBothOnceFollowsTheJarAndRefusesTheirUninstall() throws IOException {
        Path plugins = Files.createDirectories(this.root.resolve("plugins"));
        Path update = this.root.resolve("update");
        jar(plugins, "MCLibs-0.16.0.jar", "MCLibs", "0.16.0");
        jar(plugins, "MCPackage.jar", "MCPackage", "0.26.0");
        VersionNotes notes = new VersionNotes(new PluginFolder(this.root.resolve("data")));
        BuiltInPlugins builtIns = new BuiltInPlugins(notes, plugins, update);

        assertEquals(2, builtIns.register().size());
        assertTrue(builtIns.register().isEmpty());
        PluginNote libs = notes.named("MCLibs").orElseThrow();
        assertTrue(libs.isComplete());
        assertEquals("MCEngine/mclibs", libs.project());

        jar(plugins, "MCLibs-0.16.0.jar", "MCLibs", "0.17.0");
        assertEquals("0.17.0", builtIns.register().getFirst().version());

        UninstallService uninstall = new UninstallService(notes, plugins, update, this.root.resolve("uninstall"));
        assertFalse(uninstall.uninstallNow(PlatformType.GITHUB, "MCEngine/mclibs").success());
        assertEquals(2, notes.all().size());
    }

    private static void jar(Path plugins, String file, String name, String version) throws IOException {
        Files.write(plugins.resolve(file), FakeTransport.jar("name: " + name + "\nversion: " + version + "\n"));
    }
}
