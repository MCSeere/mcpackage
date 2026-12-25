package io.github.mcseere.mcpackage.common.service;

import io.github.mcseere.mcpackage.api.model.InstalledPackage;
import io.github.mcseere.mcpackage.common.descriptor.JarDescriptorReader;
import io.github.mcseere.mcpackage.common.state.PackageStates;

import java.io.IOException;
import java.nio.file.DirectoryStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Optional;

/**
 * Finds a plugin that is already on the server under another file name or
 * from another platform, so one plugin is never installed twice.
 *
 * <p>Platforms name the same plugin differently ({@code luckperms} on
 * Modrinth, {@code LuckPerms/LuckPerms} on GitHub), so project ids say
 * nothing about it. What Bukkit refuses to load twice is the {@code name:}
 * a jar's descriptor declares, so that is what is compared, case ignored,
 * against every jar in the plugins folder.</p>
 */
final class InstalledPlugins {

    /**
     * Prevents instantiation: this class is a holder of a static check.
     */
    private InstalledPlugins() {
    }

    /**
     * Says which installed plugin a staged download duplicates.
     *
     * @param staged           The staged download.
     * @param pluginsDirectory The server's plugins folder.
     * @param store            The records, to name the platform that installed it.
     * @return Empty when the plugin is not there yet, or the jar declares no name;
     *         otherwise a sentence naming the plugin and where it came from.
     */
    static Optional<String> duplicateOf(Path staged, Path pluginsDirectory, PackageStates store) {
        String declared = JarDescriptorReader.name(staged).orElse("");
        if (declared.isEmpty() || !Files.isDirectory(pluginsDirectory)) {
            return Optional.empty();
        }
        List<Path> existing = jarsNamed(declared, pluginsDirectory);
        if (existing.isEmpty()) {
            return Optional.empty();
        }
        String fileName = existing.get(0).getFileName().toString();
        return Optional.of(declared + " is already installed " + origin(fileName, store) + " as " + fileName);
    }

    /**
     * Finds the jars in the plugins folder that declare a plugin name.
     *
     * @param declared         The plugin name.
     * @param pluginsDirectory The server's plugins folder.
     * @return The jars; empty when there is none or the folder cannot be read.
     */
    static List<Path> jarsNamed(String declared, Path pluginsDirectory) {
        List<Path> found = new ArrayList<>();
        try (DirectoryStream<Path> files = Files.newDirectoryStream(pluginsDirectory)) {
            for (Path file : files) {
                if (file.getFileName().toString().toLowerCase(Locale.ROOT).endsWith(".jar") && Files.isRegularFile(file)
                        && declared.equalsIgnoreCase(JarDescriptorReader.name(file).orElse(""))) {
                    found.add(file);
                }
            }
        } catch (IOException | SecurityException e) {
            // An unreadable folder hides nothing new: moving the download in fails the same way.
            return List.of();
        }
        return found;
    }

    /**
     * Says where an installed jar came from.
     *
     * @param fileName The jar's file name.
     * @param store    The records.
     * @return "from {Platform} ({project} {version})", or a note that no record names it.
     */
    private static String origin(String fileName, PackageStates store) {
        List<InstalledPackage> records;
        try {
            records = store.all();
        } catch (IllegalStateException e) {
            return "(its record could not be read: " + e.getMessage() + ")";
        }
        return records.stream()
                .filter(r -> r.fileName().equalsIgnoreCase(fileName))
                .findFirst()
                .map(r -> "from " + r.platform().displayName() + " (" + r.projectId() + " " + r.version() + ")")
                .orElse("with no MCPackage record (put there by hand, or uninstalled and waiting for a restart)");
    }
}
