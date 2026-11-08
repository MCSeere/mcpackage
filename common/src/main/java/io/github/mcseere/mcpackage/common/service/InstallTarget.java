package io.github.mcseere.mcpackage.common.service;

import io.github.mcseere.mcpackage.api.IPlatformProvider;
import io.github.mcseere.mcpackage.api.ProviderException;
import io.github.mcseere.mcpackage.api.ProviderException.Reason;
import io.github.mcseere.mcpackage.api.model.PackageVersion;
import io.github.mcseere.mcpackage.common.ai.FileSelector;
import io.github.mcseere.mcpackage.common.ai.JarChoices;

import java.util.List;
import java.util.concurrent.CompletableFuture;

/**
 * The version and file an install downloads, and how that file was chosen.
 *
 * <p>An agent that names the file it chose gets exactly that file, and nothing
 * is asked. Otherwise the version is fetched once and its jars are listed: a
 * single jar is taken as it is, and between several the configured AI chooses
 * the one that runs on this server, such as the Folia build over the Spigot
 * one. When the AI is not configured or answers nothing usable, the first jar
 * is taken, as {@link PackageVersion#jar()} picks it, and the note says why.</p>
 *
 * @param version The version or tag; null or blank for the newest.
 * @param file    The version's file to fetch.
 * @param note    How the file was chosen, for the report; empty when the caller named it.
 */
record InstallTarget(String version, String file, String note) {

    /**
     * Chooses what to download.
     *
     * @param provider   The provider.
     * @param projectId  The project.
     * @param version    The version or tag; null or blank for the newest.
     * @param targetFile The file the caller named; null or blank to choose one.
     * @param selector   Asks the AI which of several jars to take.
     * @return A future completing with the target.
     */
    static CompletableFuture<InstallTarget> choose(IPlatformProvider provider, String projectId, String version,
                                                   String targetFile, FileSelector selector) {
        if (targetFile != null && !targetFile.isBlank()) {
            return CompletableFuture.completedFuture(new InstallTarget(version, targetFile.strip(), ""));
        }
        CompletableFuture<PackageVersion> resolved = (version == null || version.isBlank())
                ? provider.latestVersion(projectId) : provider.version(projectId, version.strip());
        return resolved.thenCompose(found -> chooseJar(provider, found, selector));
    }

    /**
     * Picks one of a version's jars.
     *
     * @param provider The provider, for the error message.
     * @param found    The resolved version.
     * @param selector Asks the AI which of several jars to take.
     * @return A future completing with the target.
     */
    private static CompletableFuture<InstallTarget> chooseJar(IPlatformProvider provider, PackageVersion found,
                                                              FileSelector selector) {
        List<String> jars = JarChoices.jars(found);
        if (jars.isEmpty()) {
            throw new ProviderException(Reason.NOT_FOUND, provider.platform().displayName() + " "
                    + found.projectId() + " " + found.version() + " has no .jar file.");
        }
        if (jars.size() == 1) {
            return CompletableFuture.completedFuture(new InstallTarget(found.versionId(), jars.get(0), ""));
        }
        return selector.select(List.of(JarChoices.choice(found, ""))).thenApply(selection -> {
            String chosen = selection.file(0);
            return chosen.isEmpty()
                    ? new InstallTarget(found.versionId(), jars.get(0), "the AI did not choose (" + selection.note()
                            + "), so the first of " + jars.size() + " jars was taken")
                    : new InstallTarget(found.versionId(), chosen, "chosen by the AI from " + jars.size() + " jars");
        });
    }
}
