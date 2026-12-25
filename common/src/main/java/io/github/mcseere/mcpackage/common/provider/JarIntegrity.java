package io.github.mcseere.mcpackage.common.provider;

import io.github.mcseere.mcpackage.api.ProviderException;
import io.github.mcseere.mcpackage.api.ProviderException.Reason;
import io.github.mcseere.mcpackage.api.model.PackageFile;

import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;
import java.util.Locale;
import java.util.Map;

/**
 * Compares a download with the size and checksum its platform lists.
 */
final class JarIntegrity {

    /**
     * The checksum kinds platforms publish, with their Java names.
     */
    private static final Map<String, String> ALGORITHMS = Map.of("sha256", "SHA-256", "sha512", "SHA-512");

    /**
     * Prevents instantiation: this class is a holder of a static check.
     */
    private JarIntegrity() {
    }

    /**
     * Refuses a download that differs from what the platform lists.
     *
     * @param bytes The download.
     * @param file  The file as the platform lists it.
     * @param hash  Its checksum, as {@code algorithm:hex}; empty when there is none.
     * @return True when the checksum matched, false when there was none to compare.
     * @throws ProviderException When the size or the checksum differs.
     */
    static boolean verify(byte[] bytes, PackageFile file, String hash) {
        if (file.size() >= 0 && file.size() != bytes.length) {
            throw changed(file, "it has " + bytes.length + " bytes instead of " + file.size());
        }
        String[] parts = hash.toLowerCase(Locale.ROOT).split(":", 2);
        String algorithm = ALGORITHMS.get(parts[0]);
        if (algorithm == null || parts.length < 2 || parts[1].isBlank()) {
            return false;
        }
        if (!HexFormat.of().formatHex(digest(algorithm, bytes)).equals(parts[1].strip())) {
            throw changed(file, "its " + algorithm + " checksum is wrong");
        }
        return true;
    }

    private static byte[] digest(String algorithm, byte[] bytes) {
        try {
            return MessageDigest.getInstance(algorithm).digest(bytes);
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(algorithm + " is part of every Java runtime", e);
        }
    }

    private static ProviderException changed(PackageFile file, String how) {
        return new ProviderException(Reason.INVALID_RESPONSE, "The download of " + file.name()
                + " is not the file the platform lists: " + how + ". Nothing was written.");
    }
}
