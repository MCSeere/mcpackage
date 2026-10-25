package io.github.mcseere.mcpackage.api.model;

import java.util.List;
import java.util.Optional;

/**
 * One published version of a project.
 *
 * @param platform    The platform it was published on.
 * @param projectId   The project it belongs to.
 * @param versionId   The id the platform addresses this version by, such as a
 *                    Git tag or a Modrinth version id.
 * @param version     The version people read, such as {@code 1.4.2}.
 * @param publishedAt When it was published, as the platform wrote it; empty when unknown.
 * @param files       The files attached to it; may be empty.
 */
public record PackageVersion(PlatformType platform, String projectId, String versionId, String version,
                             String publishedAt, List<PackageFile> files) {

    /**
     * Normalizes fields so they are never null.
     */
    public PackageVersion {
        projectId = Text.orEmpty(projectId);
        version = Text.orEmpty(version);
        versionId = Text.orEmpty(versionId).isEmpty() ? version : versionId;
        publishedAt = Text.orEmpty(publishedAt);
        files = (files == null) ? List.of() : List.copyOf(files);
    }

    /**
     * Picks the plugin jar among the files: the first one ending in {@code .jar}.
     *
     * @return The jar, or empty when the version has none.
     */
    public Optional<PackageFile> jar() {
        return this.files.stream().filter(PackageFile::isJar).findFirst();
    }
}
