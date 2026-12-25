package io.github.mcseere.mcpackage.common.descriptor;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Optional;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;

/**
 * Reads the plugin descriptor of a jar.
 */
public final class JarDescriptorReader {

    /**
     * The descriptors looked for, in order of preference.
     */
    private static final String[] DESCRIPTORS = {"paper-plugin.yml", "plugin.yml"};

    /**
     * The largest descriptor read, so a hostile jar cannot exhaust memory.
     */
    private static final int MAX_DESCRIPTOR_BYTES = 1024 * 1024;

    /**
     * Prevents instantiation: this class is a holder of static helpers.
     */
    private JarDescriptorReader() {
    }

    /**
     * Reports whether bytes start like a zip, which every jar is.
     *
     * @param bytes The bytes.
     * @return True for a zip header.
     */
    public static boolean isJar(byte[] bytes) {
        return bytes != null && bytes.length >= 4 && bytes[0] == 'P' && bytes[1] == 'K' && bytes[2] == 3 && bytes[3] == 4;
    }

    /**
     * Reads the descriptor of a jar on disk, such as one in the plugins folder.
     *
     * <p>The jar is opened read-only with a {@link ZipFile} that is closed
     * again before this returns. A file that is missing, locked, unreadable or
     * not a zip reads as empty rather than failing, so a check over every
     * installed plugin carries on past one bad file.</p>
     *
     * @param jar The jar's path.
     * @return The {@code paper-plugin.yml} text if there is one, else the
     *         {@code plugin.yml} text; empty when neither can be read.
     */
    public static Optional<String> read(Path jar) {
        if (jar == null || !Files.isRegularFile(jar)) {
            return Optional.empty();
        }
        try (ZipFile zip = new ZipFile(jar.toFile())) {
            for (String descriptor : DESCRIPTORS) {
                ZipEntry entry = zip.getEntry(descriptor);
                if (entry != null && !entry.isDirectory()) {
                    try (InputStream in = zip.getInputStream(entry)) {
                        return Optional.of(new String(in.readNBytes(MAX_DESCRIPTOR_BYTES), StandardCharsets.UTF_8));
                    }
                }
            }
            return Optional.empty();
        } catch (IOException | SecurityException e) {
            return Optional.empty();
        }
    }

    /**
     * Reads the version a jar on disk declares.
     *
     * @param jar The jar's path.
     * @return The descriptor's {@code version:}, or empty when it cannot be read.
     */
    public static Optional<String> version(Path jar) {
        return read(jar).map(PluginDescriptorParser::version).filter(v -> !v.isEmpty());
    }

    /**
     * Reads the plugin name a jar on disk declares.
     *
     * @param jar The jar's path.
     * @return The descriptor's {@code name:}, or empty when it cannot be read.
     */
    public static Optional<String> name(Path jar) {
        return read(jar).map(PluginDescriptorParser::name).filter(v -> !v.isEmpty());
    }
}
