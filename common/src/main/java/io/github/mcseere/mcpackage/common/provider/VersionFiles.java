package io.github.mcseere.mcpackage.common.provider;

import io.github.mcseere.mcpackage.api.ProviderException;
import io.github.mcseere.mcpackage.api.ProviderException.Reason;
import io.github.mcseere.mcpackage.api.model.PackageFile;
import io.github.mcseere.mcpackage.api.model.PackageVersion;

/**
 * Picks the file a caller asked for among a version's files.
 */
final class VersionFiles {

    /**
     * Prevents instantiation: this class is a holder of a static check.
     */
    private VersionFiles() {
    }

    /**
     * Finds the file a caller asked for among a version's files.
     *
     * <p>There is no fallback: a blank name, a name the version does not list
     * and a file that is not a jar are each refused, naming the files the
     * version has so the caller can choose again.</p>
     *
     * @param name       The platform's display name, for messages.
     * @param version    The version.
     * @param targetFile The file name asked for.
     * @return The file.
     * @throws ProviderException When the name is blank, unknown or not a jar.
     */
    static PackageFile locate(String name, PackageVersion version, String targetFile) {
        String listed = version.fileNames().isEmpty() ? "it has no files"
                : "its files are " + String.join(", ", version.fileNames());
        if (targetFile == null || targetFile.isBlank()) {
            throw new ProviderException(Reason.INVALID_INPUT, "Name the file to download; " + listed + ".");
        }
        PackageFile file = version.file(targetFile).orElseThrow(() -> new ProviderException(Reason.NOT_FOUND,
                name + " " + version.projectId() + " " + version.version() + " has no file named '"
                        + targetFile.strip() + "'; " + listed + "."));
        if (!file.isJar()) {
            throw new ProviderException(Reason.INVALID_INPUT, file.name() + " is not a .jar file; " + listed + ".");
        }
        return file;
    }
}
