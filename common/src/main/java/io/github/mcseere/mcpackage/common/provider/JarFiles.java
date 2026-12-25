package io.github.mcseere.mcpackage.common.provider;

import io.github.mcseere.mcpackage.api.ProviderException;
import io.github.mcseere.mcpackage.api.ProviderException.Reason;
import io.github.mcseere.mcpackage.common.descriptor.JarDescriptorReader;
import io.github.mcseere.mcpackage.common.descriptor.PluginDescriptorParser;

import java.io.IOException;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.Locale;
import java.util.Optional;

/**
 * Writes downloaded jars to disk safely.
 *
 * <p>The file name a platform suggests is never trusted: it is reduced to one
 * plain file name, so a download can only ever land in the directory it was
 * meant for. The bytes must look like a jar, and are written to a temporary file
 * first and moved into place, so a half-written jar is never left behind.</p>
 */
public final class JarFiles {

    /**
     * Prevents instantiation: this class is a holder of static helpers.
     */
    private JarFiles() {
    }

    /**
     * Reduces a suggested name to a safe jar file name.
     *
     * @param suggested The suggested name; may be null or contain a path.
     * @param fallback  The name to use when nothing usable is left.
     * @return A name of letters, digits, {@code . _ + -} only, ending in {@code .jar}.
     */
    public static String safeName(String suggested, String fallback) {
        String name = (suggested == null) ? "" : suggested;
        int slash = Math.max(name.lastIndexOf('/'), name.lastIndexOf('\\'));
        name = name.substring(slash + 1).replaceAll("[^A-Za-z0-9._+-]", "_").replaceAll("^\\.+", "");
        if (name.isBlank() || name.chars().allMatch(c -> c == '_' || c == '.')) {
            name = fallback.replaceAll("[^A-Za-z0-9._+-]", "_");
        }
        if (!name.toLowerCase(Locale.ROOT).endsWith(".jar")) {
            name = name + ".jar";
        }
        return name;
    }

    /**
     * Names a download the same way for every version of a plugin.
     *
     * <p>The jar's own {@code plugin.yml} or {@code paper-plugin.yml}
     * {@code name:} comes first, because it is the same for every version and
     * every server build: a jar the platform calls {@code LuckPerms-Bukkit-5.4.102.jar}
     * is written as {@code LuckPerms.jar}. A jar without one takes the
     * platform's file name with its version stripped, see {@link #stripVersion(String)}.
     * Which version is installed is then known only from the state record.</p>
     *
     * @param bytes     The jar's bytes.
     * @param suggested The file name the platform gave it.
     * @param fallback  The name used when neither gives one, such as the project id.
     * @return A safe {@code .jar} file name with no version in it.
     */
    public static String staticName(byte[] bytes, String suggested, String fallback) {
        String declared = descriptor(bytes).map(PluginDescriptorParser::name).orElse("");
        if (!declared.isBlank()) {
            return safeName(declared, fallback);
        }
        return stripVersion(safeName(suggested, fallback));
    }

    /**
     * Strips the version from a jar file name.
     *
     * <p>The name is split on {@code -} and {@code _}; from the first part
     * after the first that starts with a digit (or {@code v} and a digit),
     * everything is dropped: {@code Econ-2.0.1.jar} and
     * {@code worldedit-bukkit-7.3.0-SNAPSHOT.jar} become {@code Econ.jar} and
     * {@code worldedit-bukkit.jar}. A name with no such part is kept.</p>
     *
     * @param fileName The file name, ending in {@code .jar}.
     * @return The name without its version.
     */
    public static String stripVersion(String fileName) {
        String base = fileName.toLowerCase(Locale.ROOT).endsWith(".jar")
                ? fileName.substring(0, fileName.length() - 4) : fileName;
        String[] parts = base.split("(?=[-_])");
        StringBuilder kept = new StringBuilder(parts[0]);
        for (int i = 1; i < parts.length; i++) {
            if (parts[i].substring(1).matches("(?i)v?\\d.*")) {
                break;
            }
            kept.append(parts[i]);
        }
        String name = kept.toString();
        return (name.isBlank() ? base : name) + ".jar";
    }

    /**
     * Writes a jar into a directory.
     *
     * @param bytes     The jar's bytes.
     * @param directory The directory; created when missing.
     * @param fileName  A file name already made safe by {@link #safeName}.
     * @return Where it was written.
     * @throws ProviderException When the bytes are not a jar or cannot be written.
     */
    public static Path write(byte[] bytes, Path directory, String fileName) {
        if (!JarDescriptorReader.isJar(bytes)) {
            throw new ProviderException(Reason.INVALID_RESPONSE,
                    "The download is not a jar file, so nothing was written.");
        }
        try {
            Files.createDirectories(directory);
            Path target = directory.resolve(fileName).normalize();
            if (!target.getParent().equals(directory.normalize())) {
                throw new ProviderException(Reason.STORAGE, "Refused to write outside " + directory + ".");
            }
            Path temp = Files.createTempFile(directory, ".mcpackage-", ".part");
            try {
                Files.write(temp, bytes);
                try {
                    Files.move(temp, target, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
                } catch (AtomicMoveNotSupportedException e) {
                    Files.move(temp, target, StandardCopyOption.REPLACE_EXISTING);
                }
            } catch (IOException e) {
                Files.deleteIfExists(temp);
                throw e;
            }
            return target;
        } catch (IOException e) {
            throw new ProviderException(Reason.STORAGE, "Could not write " + fileName + ": " + e.getMessage(), e);
        }
    }

    /**
     * Reads the descriptor of a downloaded jar.
     *
     * @param jar The jar's bytes.
     * @return The descriptor text; {@code paper-plugin.yml} when both exist,
     *         empty when neither does or the bytes are not a jar.
     * @throws ProviderException When the temporary folder cannot be written.
     */
    public static Optional<String> descriptor(byte[] jar) {
        if (!JarDescriptorReader.isJar(jar)) {
            return Optional.empty();
        }
        // The zip directory on disk is read, so no other entry of a hostile jar is ever unpacked.
        Path temp = null;
        try {
            temp = Files.createTempFile("mcpackage-", ".jar");
            Files.write(temp, jar);
            return JarDescriptorReader.read(temp);
        } catch (IOException e) {
            throw new ProviderException(Reason.STORAGE, "Could not check the jar in the temporary folder: " + e.getMessage(), e);
        } finally {
            deleteQuietly(temp);
        }
    }

    private static void deleteQuietly(Path file) {
        try {
            if (file != null) {
                Files.deleteIfExists(file);
            }
        } catch (IOException e) {
            // Left in the temporary folder, which the system empties.
        }
    }
}
