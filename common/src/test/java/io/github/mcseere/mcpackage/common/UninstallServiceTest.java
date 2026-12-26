package io.github.mcseere.mcpackage.common;

import io.github.mcengine.mclibs.common.disk.PluginFolder;
import io.github.mcseere.mcpackage.api.model.InstalledPackage;
import io.github.mcseere.mcpackage.api.model.PlatformType;
import io.github.mcseere.mcpackage.common.service.UninstallReport;
import io.github.mcseere.mcpackage.common.service.UninstallService;
import io.github.mcseere.mcpackage.common.state.VersionNotes;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class UninstallServiceTest {

    private static UninstallService service(Path root, VersionNotes store) {
        return new UninstallService(store, root.resolve("plugins"), root.resolve("plugins/MCPackage/update"),
                root.resolve("plugins/MCPackage/uninstall"));
    }

    @Test
    void removesTheRecordDiscardsTheUpdateAndMarksTheJar(@TempDir Path root) throws Exception {
        VersionNotes store = new VersionNotes(new PluginFolder(root.resolve("state")));
        store.record(new InstalledPackage(PlatformType.MODRINTH, "econ", "id-1.0", "1.0", "Econ.jar", "then"));
        Path plugins = Files.createDirectories(root.resolve("plugins"));
        Files.write(plugins.resolve("Econ.jar"), FakeTransport.jar("name: Econ\n"));
        Path update = Files.createDirectories(plugins.resolve("MCPackage/update"));
        Files.write(update.resolve("Econ.jar"), FakeTransport.jar("name: Econ\nversion: 1.1\n"));

        UninstallReport report = service(root, store).uninstall(PlatformType.MODRINTH, "ECON").join();

        assertTrue(report.success(), report.summary());
        assertFalse(report.hasFailures());
        assertTrue(store.find(PlatformType.MODRINTH, "econ").isEmpty());
        assertFalse(Files.exists(update.resolve("Econ.jar")));
        assertTrue(Files.exists(plugins.resolve("MCPackage/uninstall/Econ.jar")));
        // The jar stays until the server stops: the platform layer deletes it.
        assertTrue(Files.exists(plugins.resolve("Econ.jar")));
        assertTrue(report.summary().contains("next start"), report.summary());
    }

    @Test
    void marksTheOldJarOfARenamingUpdate(@TempDir Path root) throws Exception {
        VersionNotes store = new VersionNotes(new PluginFolder(root.resolve("state")));
        store.record(new InstalledPackage(PlatformType.MODRINTH, "econ", "id-1.1", "1.1", "NewName.jar", "then"));
        Path plugins = Files.createDirectories(root.resolve("plugins"));
        Files.write(plugins.resolve("OldName.jar"), FakeTransport.jar("name: Econ\n"));
        Path update = Files.createDirectories(plugins.resolve("MCPackage/update"));
        Files.write(update.resolve("NewName.jar"), FakeTransport.jar("name: Econ\nversion: 1.1\n"));

        UninstallReport report = service(root, store).uninstallNow(PlatformType.MODRINTH, "econ");

        assertTrue(report.summary().contains("OldName.jar is deleted"), report.summary());
        assertTrue(Files.exists(plugins.resolve("MCPackage/uninstall/OldName.jar")));
        assertFalse(Files.exists(update.resolve("NewName.jar")));
    }

    @Test
    void refusesAProjectNotRecordedOnThatPlatformAndNamesTheOneItIsOn(@TempDir Path root) {
        VersionNotes store = new VersionNotes(new PluginFolder(root.resolve("state")));
        store.record(new InstalledPackage(PlatformType.GITHUB, "Owner/econ", "v1", "1.0", "Econ.jar", "then"));

        UninstallReport report = service(root, store).uninstallNow(PlatformType.MODRINTH, "owner/econ");

        assertFalse(report.success());
        assertTrue(report.hasFailures());
        assertTrue(report.summary().contains("/package uninstall github Owner/econ"), report.summary());
        assertTrue(store.find(PlatformType.GITHUB, "Owner/econ").isPresent());
    }

    @Test
    void removesARecordWhoseJarIsAlreadyGone(@TempDir Path root) {
        VersionNotes store = new VersionNotes(new PluginFolder(root.resolve("state")));
        store.record(new InstalledPackage(PlatformType.HANGAR, "Vault", "", "1.7", "Vault.jar", ""));

        UninstallReport report = service(root, store).uninstallNow(PlatformType.HANGAR, "vault");

        assertTrue(report.success(), report.summary());
        assertTrue(store.all().isEmpty());
        assertFalse(Files.exists(root.resolve("plugins/MCPackage/uninstall/Vault.jar")));
    }
}
