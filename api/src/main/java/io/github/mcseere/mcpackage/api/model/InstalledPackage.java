package io.github.mcseere.mcpackage.api.model;

/**
 * A plugin MCPackage installed, as its platform's state file records it.
 *
 * @param platform    The platform it came from.
 * @param projectId   The project it belongs to.
 * @param versionId   The id of the installed version.
 * @param version     The installed version people read.
 * @param fileName    The jar's file name in the plugins folder.
 * @param installedAt When it was written, as an ISO-8601 instant.
 */
public record InstalledPackage(PlatformType platform, String projectId, String versionId, String version,
                               String fileName, String installedAt) {

    /**
     * Normalizes text fields so they are never null.
     */
    public InstalledPackage {
        projectId = Text.orEmpty(projectId);
        version = Text.orEmpty(version);
        versionId = Text.orEmpty(versionId).isEmpty() ? version : versionId;
        fileName = Text.orEmpty(fileName);
        installedAt = Text.orEmpty(installedAt);
    }
}
