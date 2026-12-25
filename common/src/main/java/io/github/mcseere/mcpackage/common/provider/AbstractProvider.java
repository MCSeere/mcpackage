package io.github.mcseere.mcpackage.common.provider;

import io.github.mcengine.mclibs.common.central.auth.Sha256;
import io.github.mcseere.mcpackage.api.IPlatformProvider;
import io.github.mcseere.mcpackage.api.ProviderException;
import io.github.mcseere.mcpackage.api.model.DownloadResult;
import io.github.mcseere.mcpackage.api.model.PackageDependency;
import io.github.mcseere.mcpackage.api.model.PackageFile;
import io.github.mcseere.mcpackage.api.model.PackageVersion;
import io.github.mcseere.mcpackage.api.model.PlatformType;
import io.github.mcseere.mcpackage.common.descriptor.PluginDescriptorParser;

import java.nio.file.Path;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.CompletableFuture;

/**
 * What every provider shares: resolving a version, writing its jar and reading
 * the dependencies its jar declares.
 *
 * <p>Every future a provider returns fails only with a {@link ProviderException}
 * (possibly wrapped in a {@link java.util.concurrent.CompletionException}),
 * never a raw I/O error.</p>
 */
public abstract class AbstractProvider implements IPlatformProvider {

    /**
     * The platform served.
     */
    private final PlatformType platform;

    /**
     * Builds the provider.
     *
     * @param platform The platform served.
     */
    protected AbstractProvider(PlatformType platform) {
        this.platform = platform;
    }

    @Override
    public final PlatformType platform() {
        return this.platform;
    }

    /**
     * Gets the platform's display name, for messages.
     *
     * @return The name.
     */
    protected final String name() {
        return this.platform.displayName();
    }

    /**
     * Fetches one file of a resolved version.
     *
     * @param version The version.
     * @param file    The file to fetch, one of the version's own files.
     * @return A future completing with the jar's bytes and suggested file name.
     */
    protected abstract CompletableFuture<JarPayload> fetchFile(PackageVersion version, PackageFile file);

    /**
     * Gets the checksum the platform publishes for a file.
     *
     * @param file The file.
     * @return A future completing with {@code algorithm:hex}, empty when the platform publishes none.
     */
    protected CompletableFuture<String> publishedHash(PackageFile file) {
        return CompletableFuture.completedFuture(file.hash());
    }

    /**
     * Downloaded jar bytes and the name the platform gave them.
     *
     * @param bytes    The jar's bytes.
     * @param fileName The suggested file name.
     */
    protected record JarPayload(byte[] bytes, String fileName) {
    }

    /**
     * Resolves a version: the newest when none is named.
     *
     * @param projectId The project.
     * @param version   The version or tag; null or blank for the newest.
     * @return A future completing with the version.
     */
    protected final CompletableFuture<PackageVersion> resolve(String projectId, String version) {
        return (version == null || version.isBlank()) ? latestVersion(projectId) : version(projectId, version.strip());
    }

    @Override
    public CompletableFuture<DownloadResult> download(String projectId, String version, String targetFile, Path directory,
                                                      String fileName) {
        return resolve(projectId, version).thenCompose(resolved -> {
            PackageFile file = VersionFiles.locate(name(), resolved, targetFile);
            return publishedHash(file).thenCompose(hash -> fetchFile(resolved, file)
                    .thenApply(jar -> write(resolved, file, hash, jar, directory, fileName)));
        });
    }

    /**
     * Checks downloaded bytes against what the platform lists and writes them.
     *
     * @param version   The version.
     * @param file      The version's file.
     * @param hash      The checksum the platform publishes; empty for none.
     * @param jar       The download.
     * @param directory The directory to write into.
     * @param fileName  The name to write it under; null or blank for the plugin's own name.
     * @return What was written.
     */
    private DownloadResult write(PackageVersion version, PackageFile file, String hash, JarPayload jar, Path directory,
                                 String fileName) {
        boolean verified = JarIntegrity.verify(jar.bytes(), file, hash);
        // No version in the name: the state record alone says which version is installed.
        String fallback = version.projectId().replaceAll(".*/", "");
        String name = (fileName == null || fileName.isBlank())
                ? JarFiles.staticName(jar.bytes(), jar.fileName(), fallback)
                : JarFiles.safeName(fileName, fallback);
        Path written = JarFiles.write(jar.bytes(), directory, name);
        return new DownloadResult(this.platform, version.projectId(), version.versionId(), version.version(),
                written, jar.bytes().length, Sha256.hex(jar.bytes()), verified);
    }

    /**
     * Reads dependencies from the version's own jar, for platforms that
     * publish no dependency metadata. Only the descriptor is read and nothing
     * is written, so the version's first jar stands in for the plugin.
     *
     * @param version The version.
     * @return A future completing with what the jar's descriptor declares.
     */
    protected final CompletableFuture<List<PackageDependency>> dependenciesFromJar(PackageVersion version) {
        Optional<PackageFile> jar = version.jar();
        if (jar.isEmpty()) {
            return CompletableFuture.completedFuture(List.of());
        }
        return fetchFile(version, jar.get()).thenApply(payload -> JarFiles.descriptor(payload.bytes())
                .map(PluginDescriptorParser::parse)
                .orElse(List.of()));
    }
}
