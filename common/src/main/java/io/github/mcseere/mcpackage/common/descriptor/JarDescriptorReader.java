package io.github.mcseere.mcpackage.common.descriptor;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.Optional;
import java.util.zip.ZipEntry;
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
