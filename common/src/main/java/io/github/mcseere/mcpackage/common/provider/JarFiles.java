package io.github.mcseere.mcpackage.common.provider;

import io.github.mcseere.mcpackage.api.ProviderException;
import io.github.mcseere.mcpackage.api.ProviderException.Reason;
import io.github.mcseere.mcpackage.common.descriptor.JarDescriptorReader;

import java.io.IOException;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.Locale;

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
}
