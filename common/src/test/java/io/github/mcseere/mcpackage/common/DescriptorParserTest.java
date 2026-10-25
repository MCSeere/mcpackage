package io.github.mcseere.mcpackage.common;

import io.github.mcseere.mcpackage.api.model.DependencyKind;
import io.github.mcseere.mcpackage.api.model.PackageDependency;
import io.github.mcseere.mcpackage.common.descriptor.JarDescriptorReader;
import io.github.mcseere.mcpackage.common.descriptor.PluginDescriptorParser;
import io.github.mcseere.mcpackage.common.descriptor.ReadmeDependencyParser;
import org.junit.jupiter.api.Test;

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
        assertEquals("name: X\ndepend: [Vault]\n", JarDescriptorReader.read(jar).orElseThrow());
        assertTrue(JarDescriptorReader.read("<html>".getBytes()).isEmpty());
    }
}
