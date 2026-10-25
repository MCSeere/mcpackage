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
     * <p>Only a caller with no agent to choose for it, such as
     * {@code /package install} or {@code /package update}, picks a file this
     * way; a download is always told which file to fetch.</p>
     *
     * @return The jar, or empty when the version has none.
     */
    public Optional<PackageFile> jar() {
        return this.files.stream().filter(PackageFile::isJar).findFirst();
    }

    /**
     * Finds one attached file by its name: an exact match first, then one
     * differing only in case.
     *
     * @param name The file name, as {@link #files()} lists it.
     * @return The file, or empty when the version has no file of that name.
     */
    public Optional<PackageFile> file(String name) {
        String wanted = Text.orEmpty(name).strip();
        if (wanted.isEmpty()) {
            return Optional.empty();
        }
        return this.files.stream().filter(f -> f.name().equals(wanted)).findFirst()
                .or(() -> this.files.stream().filter(f -> f.name().equalsIgnoreCase(wanted)).findFirst());
    }

    /**
     * Lists the names of the attached files, in the order the platform gave them.
     *
     * @return The file names.
     */
    public List<String> fileNames() {
        return this.files.stream().map(PackageFile::name).toList();
    }
}
