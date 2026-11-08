package io.github.mcseere.mcpackage.api;

import io.github.mcseere.mcpackage.api.model.DownloadResult;
import io.github.mcseere.mcpackage.api.model.PackageDependency;
import io.github.mcseere.mcpackage.api.model.PackageInfo;
import io.github.mcseere.mcpackage.api.model.PackageVersion;
import io.github.mcseere.mcpackage.api.model.PlatformType;

import java.nio.file.Path;
import java.util.List;
import java.util.concurrent.CompletableFuture;

/**
 * One package platform: where plugins are discovered, versioned and downloaded.
 *
 * <p>Every method is asynchronous and never blocks the calling thread. A failure
 * completes the future exceptionally with a {@link ProviderException}, whose
 * message is safe to show to a player or hand to an AI.</p>
 *
 * <p>A project is addressed by the identifier the platform itself uses, as
 * {@link #platform()} describes: {@code owner/repo} on GitHub, a numeric id or
 * {@code group/project} path on GitLab, a slug or id on Modrinth,
 * {@code author/slug} on Hangar and a numeric resource id on SpigotMC.</p>
 */
public interface IPlatformProvider {

    /**
     * Gets the platform this provider serves.
     *
     * @return The platform.
     */
    PlatformType platform();

    /**
     * Searches the platform for plugins.
     *
     * @param query What to search for; on SpigotMC, the numeric author id.
     * @param limit The most results to return.
     * @return A future completing with the matching projects, best match first.
     */
    CompletableFuture<List<PackageInfo>> search(String query, int limit);

    /**
     * Fetches a project's newest version.
     *
     * @param projectId The project, as the platform identifies it.
     * @return A future completing with the newest version.
     */
    CompletableFuture<PackageVersion> latestVersion(String projectId);

    /**
     * Fetches one named version (a tag or version number) of a project.
     *
     * @param projectId The project, as the platform identifies it.
     * @param version   The version or tag to fetch.
     * @return A future completing with that version.
     */
    CompletableFuture<PackageVersion> version(String projectId, String version);

    /**
     * Resolves the plugins a version depends on.
     *
     * @param projectId The project, as the platform identifies it.
     * @param version   The version or tag; null or blank for the newest.
     * @return A future completing with the dependencies; empty when it has none
     *         or the platform publishes none.
     */
    CompletableFuture<List<PackageDependency>> dependencies(String projectId, String version);

    /**
     * Downloads one named file of a version into a directory.
     *
     * <p>The provider never guesses which file is wanted: it fetches exactly
     * {@code targetFile}, one of the names {@link PackageVersion#files()} lists
     * for that version, and fails with {@link ProviderException.Reason#NOT_FOUND}
     * when the version has no file of that name, or
     * {@link ProviderException.Reason#INVALID_INPUT} when it is blank or not a
     * {@code .jar}.</p>
     *
     * @param projectId  The project, as the platform identifies it.
     * @param version    The version or tag; null or blank for the newest.
     * @param targetFile The file to fetch, as the version lists it.
     * @param directory  The directory to write the jar into; created when missing.
     * @param fileName   The file name to write; null for a static name: the jar's plugin name, or the platform's file name without its version.
     * @return A future completing with what was written.
     */
    CompletableFuture<DownloadResult> download(String projectId, String version, String targetFile, Path directory,
                                               String fileName);
}
