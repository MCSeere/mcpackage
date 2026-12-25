package io.github.mcseere.mcpackage.common.service;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Locale;
import java.util.Optional;

/**
 * Moves a staged download into the plugins folder without ever overwriting a
 * file there, so an install never replaces a plugin the server is running.
 */
final class PluginsFolder {

    /**
     * Prevents instantiation: this class is a holder of static helpers.
     */
    private PluginsFolder() {
    }

    /**
     * Moves a staged jar into the plugins folder under its own name.
     *
     * @param staged           The staged jar.
     * @param pluginsDirectory The server's plugins folder.
     * @return Empty when it was moved, otherwise why it was not.
     */
    static Optional<String> moveIn(Path staged, Path pluginsDirectory) {
        String fileName = staged.getFileName().toString();
        Path target = pluginsDirectory.resolve(fileName);
        if (Files.exists(target)) {
            return Optional.of("a file named " + fileName + " is already in the plugins folder, so the download was left at "
                    + staged + ".");
        }
        try {
            Files.createDirectories(pluginsDirectory);
            Files.move(staged, target);
            return Optional.empty();
        } catch (IOException e) {
            return Optional.of("could not move " + fileName + " into the plugins folder: " + e.getMessage());
        }
    }

    /**
     * Tells whether a recorded file name is a bare jar name, with no folder in it.
     *
     * @param fileName The name.
     * @return True for a plain {@code .jar} name.
     */
    static boolean isPlainJarName(String fileName) {
        return fileName != null && !fileName.isBlank() && !fileName.contains("/") && !fileName.contains("\\")
                && !fileName.equals("..") && fileName.toLowerCase(Locale.ROOT).endsWith(".jar");
    }
}
