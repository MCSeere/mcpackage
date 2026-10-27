package io.github.mcseere.mcpackage.common.central;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.UUID;

/**
 * This game server's id on the central server: a UUID generated on first use and kept in
 * {@code server-id.txt} in the plugin's data folder, so the server's package records stay its own
 * across restarts. Copying the file to another server makes the two share one record set.
 */
public final class ServerId {

    /**
     * The file the id is kept in.
     */
    public static final String FILE = "server-id.txt";

    /**
     * Not instantiable.
     */
    private ServerId() {
    }

    /**
     * Reads this server's id, generating and writing one when there is none or it is unreadable.
     *
     * @param dataFolder The plugin's data folder.
     * @return The id.
     * @throws UncheckedIOException When a new id cannot be written.
     */
    public static UUID load(Path dataFolder) {
        Path file = dataFolder.resolve(FILE);
        if (Files.exists(file)) {
            try {
                return UUID.fromString(Files.readString(file, StandardCharsets.UTF_8).trim());
            } catch (IOException | IllegalArgumentException ignored) {
                // Fall through and replace it with a fresh id.
            }
        }
        UUID id = UUID.randomUUID();
        try {
            Files.createDirectories(dataFolder);
            Files.writeString(file, id + System.lineSeparator(), StandardCharsets.UTF_8);
        } catch (IOException e) {
            throw new UncheckedIOException("Could not write " + FILE, e);
        }
        return id;
    }
}
