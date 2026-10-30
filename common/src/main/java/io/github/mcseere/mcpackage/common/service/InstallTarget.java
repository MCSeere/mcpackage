package io.github.mcseere.mcpackage.common.service;

import io.github.mcseere.mcpackage.api.IPlatformProvider;
import io.github.mcseere.mcpackage.api.ProviderException;
import io.github.mcseere.mcpackage.api.ProviderException.Reason;
import io.github.mcseere.mcpackage.api.model.PackageFile;
import io.github.mcseere.mcpackage.api.model.PackageVersion;

import java.util.concurrent.CompletableFuture;

/**
 * The version and file an install downloads.
 *
 * <p>An agent names the file it chose, and exactly that file is fetched. A
 * caller with no agent to choose gets the version's jar as
 * {@link PackageVersion#jar()} picks it.</p>
 *
 * @param version The version or tag; null or blank for the newest.
 * @param file    The version's file to fetch.
 */
record InstallTarget(String version, String file) {

    /**
     * Chooses what to download.
     *
     * @param provider   The provider.
     * @param projectId  The project.
     * @param version    The version or tag; null or blank for the newest.
     * @param targetFile The file the caller named; null or blank for the version's jar.
     * @return A future completing with the target.
     */
    static CompletableFuture<InstallTarget> choose(IPlatformProvider provider, String projectId, String version,
                                                   String targetFile) {
        return (targetFile != null && !targetFile.isBlank())
                ? CompletableFuture.completedFuture(new InstallTarget(version, targetFile.strip()))
                : defaultJar(provider, projectId, version);
    }

    /**
     * Picks a version's jar for a caller that named no file.
     *
     * @param provider  The provider.
     * @param projectId The project.
     * @param version   The version or tag; null or blank for the newest.
     * @return A future completing with the resolved version and the jar's name.
     */
    private static CompletableFuture<InstallTarget> defaultJar(IPlatformProvider provider, String projectId, String version) {
        CompletableFuture<PackageVersion> resolved = (version == null || version.isBlank())
                ? provider.latestVersion(projectId) : provider.version(projectId, version.strip());
        return resolved.thenApply(found -> new InstallTarget(found.versionId(), found.jar().map(PackageFile::name)
                .orElseThrow(() -> new ProviderException(Reason.NOT_FOUND, provider.platform().displayName() + " "
                        + found.projectId() + " " + found.version() + " has no .jar file."))));
    }
}
