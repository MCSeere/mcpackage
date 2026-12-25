package io.github.mcseere.mcpackage.api.model;

import java.nio.file.Path;

/**
 * A jar written to disk.
 *
 * @param platform  The platform it came from.
 * @param projectId The project it belongs to.
 * @param versionId The id of the version written.
 * @param version   The version people read.
 * @param file      Where it was written.
 * @param bytes     How many bytes were written.
 * @param sha256    The SHA-256 of the jar, in hexadecimal.
 * @param verified  True when the jar matched a checksum the platform publishes; false when it publishes none.
 */
public record DownloadResult(PlatformType platform, String projectId, String versionId, String version,
                             Path file, long bytes, String sha256, boolean verified) {
}
