package io.github.mcseere.mcpackage.common.service;

import io.github.mcseere.mcpackage.api.model.PlatformType;
import io.github.mcseere.mcpackage.api.model.PluginNote;
import io.github.mcseere.mcpackage.common.descriptor.JarDescriptorReader;
import io.github.mcseere.mcpackage.common.state.VersionNotes;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * MCPackage and MCLibs are on the server before MCPackage can install anything, so it writes their
 * version files itself. An update then covers them like any plugin it installed.
 */
public record BuiltInPlugins(VersionNotes notes, Path pluginsDirectory, Path updateDirectory) {

    /** The plugin name each jar declares, and the GitHub repository that releases it. */
    private record BuiltIn(String name, String repository) {
    }

    private static final List<BuiltIn> ALL = List.of(
            new BuiltIn("MCLibs", "MCEngine/mclibs"), new BuiltIn("MCPackage", "MCSeere/mcpackage"));

    /** Whether the jar is one MCPackage cannot run without. */
    static boolean holds(Path jar) {
        String declared = JarDescriptorReader.name(jar).orElse("");
        return ALL.stream().anyMatch(builtIn -> builtIn.name().equalsIgnoreCase(declared));
    }

    /**
     * Brings the version files up to the jars in the plugins folder. A source an operator named is kept.
     *
     * @return The files written; empty when all were right.
     */
    public List<PluginNote> register() {
        List<PluginNote> written = new ArrayList<>();
        for (BuiltIn builtIn : ALL) {
            register(builtIn).ifPresent(written::add);
        }
        return written;
    }

    private Optional<PluginNote> register(BuiltIn builtIn) {
        Optional<PluginNote> earlier = this.notes.pages().stream().map(VersionNotes.Page::note)
                .filter(note -> note.name().equalsIgnoreCase(builtIn.name())
                        || note.platform() == PlatformType.GITHUB && note.project().equalsIgnoreCase(builtIn.repository()))
                .findFirst();
        // A staged update is ahead of the jar that runs until the server stops.
        if (earlier.filter(note -> !note.jar().isEmpty()
                && Files.exists(this.updateDirectory.resolve(note.jar()))).isPresent()) {
            return Optional.empty();
        }
        List<Path> jars = InstalledPlugins.jarsNamed(builtIn.name(), this.pluginsDirectory);
        if (jars.isEmpty()) {
            return Optional.empty();
        }
        Path jar = jars.getFirst();
        String version = JarDescriptorReader.version(jar).orElse("");
        if (version.isEmpty()) {
            return Optional.empty();
        }
        PluginNote found = new PluginNote(earlier.map(PluginNote::name).orElse(builtIn.name()), version,
                PlatformType.GITHUB, builtIn.repository(), jar.getFileName().toString(), "", "");
        PluginNote note = earlier.map(old -> merged(old, found)).orElse(found);
        if (earlier.filter(note::equals).isPresent()) {
            return Optional.empty();
        }
        this.notes.save(note);
        return Optional.of(note);
    }

    /** The jar on disk wins over the file; the release and time stay while the version is the same. */
    private static PluginNote merged(PluginNote old, PluginNote found) {
        PluginNote source = old.hasSource() ? old : found;
        boolean same = VersionNumbers.same(old.version(), found.version());
        return new PluginNote(found.name(), same ? old.version() : found.version(), source.platform(),
                source.project(), found.jar(), same ? old.release() : "", same ? old.installedAt() : "");
    }
}
