package io.github.mcseere.mcpackage.common.descriptor;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Optional;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;
import java.util.zip.ZipInputStream;

/**
 * Reads the plugin descriptor out of a jar's bytes.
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

    /**
     * Reads the descriptor at the jar's root.
     *
     * @param jar The jar's bytes.
     * @return The descriptor text; {@code paper-plugin.yml} when both exist,
     *         empty when neither does or the bytes are not a jar.
     */
    public static Optional<String> read(byte[] jar) {
        if (!isJar(jar)) {
            return Optional.empty();
        }
        String[] found = new String[DESCRIPTORS.length];
        try (ZipInputStream zip = new ZipInputStream(new ByteArrayInputStream(jar))) {
            ZipEntry entry;
            while ((entry = zip.getNextEntry()) != null) {
                for (int i = 0; i < DESCRIPTORS.length; i++) {
                    if (DESCRIPTORS[i].equals(entry.getName())) {
                        byte[] bytes = zip.readNBytes(MAX_DESCRIPTOR_BYTES);
                        found[i] = new String(bytes, StandardCharsets.UTF_8);
                    }
                }
            }
        } catch (IOException e) {
            return Optional.empty();
        }
        for (String text : found) {
            if (text != null) {
                return Optional.of(text);
            }
        }
        return Optional.empty();
    }
}
