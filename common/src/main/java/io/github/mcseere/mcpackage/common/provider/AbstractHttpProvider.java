package io.github.mcseere.mcpackage.common.provider;

import io.github.mcseere.mcpackage.api.IPlatformProvider;
import io.github.mcseere.mcpackage.api.ProviderException;
import io.github.mcseere.mcpackage.api.model.DownloadResult;
import io.github.mcseere.mcpackage.api.model.PackageDependency;
import io.github.mcseere.mcpackage.api.model.PackageFile;
import io.github.mcseere.mcpackage.api.model.PackageVersion;
import io.github.mcseere.mcpackage.api.model.PlatformType;
import io.github.mcseere.mcpackage.api.model.ProviderSettings;
import io.github.mcseere.mcpackage.common.descriptor.JarDescriptorReader;
import io.github.mcseere.mcpackage.common.descriptor.PluginDescriptorParser;
import io.github.mcseere.mcpackage.common.descriptor.ReadmeDependencyParser;
import io.github.mcseere.mcpackage.common.http.HttpTransport;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.CompletableFuture;
import java.util.function.Function;
import java.util.function.Supplier;

/**
 * What every HTTP-backed provider shares: the settings, the download flow and
 * the template a platform fills in. The requests themselves go through
 * {@link ProviderRequests}, and the argument and future helpers live in
 * {@link ProviderCalls}.
 *
 * <p>A subclass supplies the platform's endpoints and how its answers map onto
 * the api models. Every future a provider returns fails only with a
 * {@link ProviderException} (possibly wrapped in a
 * {@link java.util.concurrent.CompletionException}), never a raw I/O error.</p>
 */
public abstract class AbstractHttpProvider implements IPlatformProvider {

    /**
     * Where a repository's descriptor is looked for, in order.
     */
    private static final List<String> DESCRIPTOR_PATHS = List.of(
            "src/main/resources/paper-plugin.yml", "src/main/resources/plugin.yml", "paper-plugin.yml", "plugin.yml");

    /**
     * The platform served.
     */
    private final PlatformType platform;

    /**
     * The base URL and token.
     */
    private final ProviderSettings settings;

    /**
     * Sends the requests, with this provider's headers.
     */
    private final ProviderRequests http;

    /**
     * Builds the provider.
     *
     * @param platform  The platform served.
     * @param transport Sends the requests.
     * @param settings  The base URL and token.
     * @param userAgent The {@code User-Agent} sent with every request.
     */
    protected AbstractHttpProvider(PlatformType platform, HttpTransport transport, ProviderSettings settings, String userAgent) {
        this.platform = platform;
        this.settings = (settings == null) ? ProviderSettings.defaults(platform) : settings;
        this.http = new ProviderRequests(platform.displayName(), transport, this.settings.baseUrl(), userAgent,
                this::authenticate);
    }

    @Override
    public final PlatformType platform() {
        return this.platform;
    }

    /**
     * Gets the configured settings.
     *
     * @return The base URL and token.
     */
    protected final ProviderSettings settings() {
        return this.settings;
    }

    /**
     * Gets the request side: the base URL, the headers, status handling and JSON.
     *
     * @return The requests.
     */
    protected final ProviderRequests http() {
        return this.http;
    }

    /**
     * Gets the platform's display name, for messages.
     *
     * @return The name.
     */
    protected final String name() {
        return this.platform.displayName();
    }

    // --- Template methods. ---

    /**
     * Adds the platform's authentication headers, when a token is configured.
     *
     * @param headers The headers to add to.
     */
    protected void authenticate(Map<String, String> headers) {
        // Most platforms read anonymously; a subclass adds its token header.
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
     * Downloaded jar bytes and the name the platform gave them.
     *
     * @param bytes    The jar's bytes.
     * @param fileName The suggested file name.
     */
    protected record JarPayload(byte[] bytes, String fileName) {
    }

    // --- The shared operations. ---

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
        return resolve(projectId, version).thenCompose(resolved -> fetchFile(resolved, VersionFiles.locate(name(), resolved, targetFile)).thenApply(jar -> {
            // No version in the name: the state record alone says which version is installed.
            String fallback = resolved.projectId().replaceAll(".*/", "");
            String name = (fileName == null || fileName.isBlank())
                    ? JarFiles.staticName(jar.bytes(), jar.fileName(), fallback)
                    : JarFiles.safeName(fileName, fallback);
            Path written = JarFiles.write(jar.bytes(), directory, name);
            return new DownloadResult(this.platform, resolved.projectId(), resolved.versionId(), resolved.version(),
                    written, jar.bytes().length);
        }));
    }

    /**
     * Reads dependencies from a source repository: its descriptor at the
     * version's tag, then the version's own jar, then the README.
     *
     * @param version The version.
     * @param file    Reads one repository file at that tag; empty when it does not exist.
     * @param readme  Reads the README at that tag; empty when there is none.
     * @return A future completing with what the first of them found declares.
     */
    protected final CompletableFuture<List<PackageDependency>> repositoryDependencies(PackageVersion version,
            Function<String, CompletableFuture<Optional<String>>> file, Supplier<CompletableFuture<Optional<String>>> readme) {
        List<Supplier<CompletableFuture<Optional<List<PackageDependency>>>>> lookups = new ArrayList<>();
        for (String path : DESCRIPTOR_PATHS) {
            lookups.add(() -> file.apply(path).thenApply(text -> text.map(PluginDescriptorParser::parse)));
        }
        if (version.jar().isPresent()) {
            lookups.add(() -> dependenciesFromJar(version).thenApply(Optional::of));
        }
        lookups.add(() -> readme.get().thenApply(text -> text.map(ReadmeDependencyParser::parse)));
        return ProviderCalls.firstPresent(lookups).thenApply(found -> found.orElse(List.of()));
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
        return fetchFile(version, jar.get()).thenApply(payload -> JarDescriptorReader.read(payload.bytes())
                .map(PluginDescriptorParser::parse)
                .orElse(List.of()));
    }
}