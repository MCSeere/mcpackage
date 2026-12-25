package io.github.mcseere.mcpackage.common;

import io.github.mcseere.mcpackage.api.model.DependencyKind;
import io.github.mcseere.mcpackage.api.model.PackageDependency;
import io.github.mcseere.mcpackage.common.descriptor.JarDescriptorReader;
import io.github.mcseere.mcpackage.common.descriptor.PluginDescriptorParser;
import io.github.mcseere.mcpackage.common.descriptor.ReadmeDependencyParser;
import io.github.mcseere.mcpackage.common.provider.JarFiles;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class DescriptorParserTest {

    @Test
    void readsPluginYmlLists() {
        String yml = """
                name: Example
                depend: [Vault, "ProtocolLib"]  # comment
                softdepend:
                  - PlaceholderAPI
                  - 'LuckPerms'
                commands:
                  depend:
                    description: not a dependency
                """;
        List<PackageDependency> deps = PluginDescriptorParser.parse(yml);
        assertEquals(List.of(
                new PackageDependency("Vault", "", DependencyKind.REQUIRED),
                new PackageDependency("ProtocolLib", "", DependencyKind.REQUIRED),
                new PackageDependency("PlaceholderAPI", "", DependencyKind.OPTIONAL),
                new PackageDependency("LuckPerms", "", DependencyKind.OPTIONAL)), deps);
    }

    @Test
    void readsPaperPluginYml() {
        String yml = """
                name: Example
                dependencies:
                  bootstrap:
                    Ignored:
                      required: true
                  server:
                    Vault:
                      load: BEFORE
                      required: true
                    WorldEdit:
                      required: false
                """;
        assertEquals(List.of(
                new PackageDependency("Vault", "", DependencyKind.REQUIRED),
                new PackageDependency("WorldEdit", "", DependencyKind.OPTIONAL)), PluginDescriptorParser.parse(yml));
    }

    @Test
    void readsReadmeSection() {
        String readme = """
                # Example
                ## Features
                - not a dependency
                ## Dependencies
                - [Vault](https://example.org) - economy
                - **PlaceholderAPI** (optional)
                ## Usage
                - nope
                """;
        assertEquals(List.of(
                new PackageDependency("Vault", "", DependencyKind.REQUIRED),
                new PackageDependency("PlaceholderAPI", "", DependencyKind.OPTIONAL)), ReadmeDependencyParser.parse(readme));
    }

    @Test
    void readsDescriptorFromJar() {
        byte[] jar = FakeTransport.jar("name: X\ndepend: [Vault]\n");
        assertTrue(JarDescriptorReader.isJar(jar));
        assertEquals("name: X\ndepend: [Vault]\n", JarFiles.descriptor(jar).orElseThrow());
        assertTrue(JarFiles.descriptor("<html>".getBytes()).isEmpty());
    }

    @Test
    void readsNameAndVersionScalars() {
        String yml = "name: 'MCAgents'  # the plugin\nversion: \"6.8.1\"\nmain: x.Y\ncommands:\n  version: nope\n";
        assertEquals("MCAgents", PluginDescriptorParser.name(yml));
        assertEquals("6.8.1", PluginDescriptorParser.version(yml));
        assertEquals("", PluginDescriptorParser.version("name: A\n"));
        assertEquals("", PluginDescriptorParser.version(null));
    }

    @Test
    void readsAJarOnDisk(@TempDir Path dir) throws IOException {
        Path jar = dir.resolve("Econ.jar");
        Files.write(jar, FakeTransport.jar("name: Econ\nversion: 2.0.1\n"));
        assertEquals("2.0.1", JarDescriptorReader.version(jar).orElseThrow());
        assertEquals("Econ", JarDescriptorReader.name(jar).orElseThrow());

        Path broken = Files.writeString(dir.resolve("broken.jar"), "not a zip");
        assertTrue(JarDescriptorReader.version(broken).isEmpty());
        assertTrue(JarDescriptorReader.version(dir.resolve("missing.jar")).isEmpty());
    }
}
