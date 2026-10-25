package io.github.mcseere.mcpackage.common.provider;

import io.github.mcseere.mcpackage.api.IPlatformProvider;
import io.github.mcseere.mcpackage.api.ProviderException;
import io.github.mcseere.mcpackage.api.ProviderException.Reason;
import io.github.mcseere.mcpackage.api.model.DownloadResult;
import io.github.mcseere.mcpackage.api.model.PackageDependency;
import io.github.mcseere.mcpackage.api.model.PackageFile;
import io.github.mcseere.mcpackage.api.model.PackageVersion;
import io.github.mcseere.mcpackage.api.model.PlatformType;
import io.github.mcseere.mcpackage.api.model.ProviderSettings;
import io.github.mcseere.mcpackage.common.descriptor.JarDescriptorReader;
import io.github.mcseere.mcpackage.common.descriptor.PluginDescriptorParser;
import io.github.mcseere.mcpackage.common.http.HttpCall;
import io.github.mcseere.mcpackage.common.http.HttpErrors;
import io.github.mcseere.mcpackage.common.http.HttpResult;
import io.github.mcseere.mcpackage.common.http.HttpTransport;
import io.github.mcseere.mcpackage.common.json.Json;
import io.github.mcseere.mcpackage.common.json.JsonNode;

import java.net.URI;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.CompletableFuture;
import java.util.function.Supplier;

/**
 * What every HTTP-backed provider shares: the transport, the settings, the
 * request headers, status handling, JSON reading and the download flow.
 *
 * <p>A subclass supplies the platform's endpoints and how its answers map onto
 * the api models. Every future a provider returns fails only with a
 * {@link ProviderException} (possibly wrapped in a
 * {@link java.util.concurrent.CompletionException}), never a raw I/O error.</p>
 */
public abstract class AbstractHttpProvider implements IPlatformProvider {

    /**
     * The platform served.
     */
    private final PlatformType platform;

    /**
     * Sends the requests.
     */
    private final HttpTransport transport;

    /**
     * The base URL and token.
     */
    private final ProviderSettings settings;

    /**
     * The {@code User-Agent} sent with every request.
     */
    private final String userAgent;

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
        this.transport = transport;
        this.settings = (settings == null) ? ProviderSettings.defaults(platform) : settings;
        this.userAgent = userAgent;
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

    /**
     * Finds the file a caller asked for among a version's files.
     *
     * <p>There is no fallback: a blank name, a name the version does not list
     * and a file that is not a jar are each refused, naming the files the
     * version has so the caller can choose again.</p>
     *
     * @param version    The version.
     * @param targetFile The file name asked for.
     * @return The file.
     * @throws ProviderException When the name is blank, unknown or not a jar.
     */
    protected final PackageFile locate(PackageVersion version, String targetFile) {
        String listed = version.fileNames().isEmpty() ? "it has no files"
                : "its files are " + String.join(", ", version.fileNames());
        if (targetFile == null || targetFile.isBlank()) {
            throw new ProviderException(Reason.INVALID_INPUT, "Name the file to download; " + listed + ".");
        }
        PackageFile file = version.file(targetFile).orElseThrow(() -> new ProviderException(Reason.NOT_FOUND,
                name() + " " + version.projectId() + " " + version.version() + " has no file named '"
                        + targetFile.strip() + "'; " + listed + "."));
        if (!file.isJar()) {
            throw new ProviderException(Reason.INVALID_INPUT, file.name() + " is not a .jar file; " + listed + ".");
        }
        return file;
    }

    @Override
    public CompletableFuture<DownloadResult> download(String projectId, String version, String targetFile, Path directory,
                                                      String fileName) {
        return resolve(projectId, version).thenCompose(resolved -> fetchFile(resolved, locate(resolved, targetFile)).thenApply(jar -> {
            String fallback = resolved.projectId().replaceAll(".*/", "") + "-" + resolved.version();
            String name = JarFiles.safeName((fileName == null || fileName.isBlank()) ? jar.fileName() : fileName, fallback);
            Path written = JarFiles.write(jar.bytes(), directory, name);
            return new DownloadResult(this.platform, resolved.projectId(), resolved.versionId(), resolved.version(),
                    written, jar.bytes().length);
        }));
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

    // --- HTTP helpers. ---

    /**
     * Builds a URI under the base URL.
     *
     * @param pathAndQuery The path, starting with {@code /} or {@code ?}, already encoded.
     * @return The URI.
     */
    protected final URI api(String pathAndQuery) {
        return URI.create(this.settings.baseUrl() + pathAndQuery);
    }

    /**
     * Builds the headers every request carries.
     *
     * @param accept The {@code Accept} header; null for none.
     * @return The headers, authentication included.
     */
    protected final Map<String, String> headers(String accept) {
        Map<String, String> headers = new LinkedHashMap<>();
        headers.put("User-Agent", this.userAgent);
        if (accept != null) {
            headers.put("Accept", accept);
        }
        authenticate(headers);
        return headers;
    }

    /**
     * Sends a request, failing the future on a non-2xx status.
     *
     * @param call The request.
     * @param what What is being fetched, for messages.
     * @return A future completing with the successful response.
     */
    protected final CompletableFuture<HttpResult> fetch(HttpCall call, String what) {
        CompletableFuture<HttpResult> sent;
        try {
            sent = this.transport.send(call);
        } catch (RuntimeException e) {
            sent = CompletableFuture.failedFuture(e);
        }
        return sent.handle((result, failure) -> {
            if (failure != null) {
                throw HttpErrors.wrap(name(), what, failure);
            }
            if (!result.isSuccess()) {
                throw HttpErrors.forStatus(name(), what, result);
            }
            return result;
        });
    }

    /**
     * Fetches and parses a JSON document under the base URL.
     *
     * @param pathAndQuery The path and query.
     * @param what         What is being fetched, for messages.
     * @return A future completing with the parsed document.
     */
    protected final CompletableFuture<JsonNode> getJson(String pathAndQuery, String what) {
        return fetch(HttpCall.get(api(pathAndQuery), headers("application/json")), what)
                .thenApply(result -> parseJson(result, what));
    }

    /**
     * Fetches text that may legitimately be absent.
     *
     * @param call The request.
     * @param what What is being fetched, for messages.
     * @return A future completing with the text, or empty on a 404.
     */
    protected final CompletableFuture<Optional<String>> getOptionalText(HttpCall call, String what) {
        return fetch(call, what).thenApply(result -> Optional.of(result.text()))
                .exceptionally(failure -> {
                    ProviderException error = HttpErrors.wrap(name(), what, failure);
                    if (error.reason() == Reason.NOT_FOUND) {
                        return Optional.empty();
                    }
                    throw error;
                });
    }

    /**
     * Tries a list of lookups in order and keeps the first that finds something.
     *
     * @param lookups The lookups, cheapest or most accurate first.
     * @param <T>     The result type.
     * @return A future completing with the first present result, or empty.
     */
    protected static <T> CompletableFuture<Optional<T>> firstPresent(List<Supplier<CompletableFuture<Optional<T>>>> lookups) {
        CompletableFuture<Optional<T>> chain = CompletableFuture.completedFuture(Optional.empty());
        for (Supplier<CompletableFuture<Optional<T>>> lookup : lookups) {
            chain = chain.thenCompose(found -> found.isPresent() ? CompletableFuture.completedFuture(found) : lookup.get());
        }
        return chain;
    }

    /**
     * Parses a JSON body, reporting an unreadable one as a provider error.
     *
     * @param result The response.
     * @param what   What was fetched, for messages.
     * @return The parsed document.
     */
    protected final JsonNode parseJson(HttpResult result, String what) {
        try {
            return Json.parse(result.text());
        } catch (IllegalArgumentException e) {
            throw new ProviderException(Reason.INVALID_RESPONSE, name() + " sent unreadable JSON for " + what + ".", e);
        }
    }

    /**
     * Builds a future already failed with a provider error.
     *
     * @param reason  Why.
     * @param message The message.
     * @param <T>     The future's type.
     * @return The failed future.
     */
    protected static <T> CompletableFuture<T> failed(Reason reason, String message) {
        return CompletableFuture.failedFuture(new ProviderException(reason, message));
    }

    /**
     * URL-encodes one query value or path segment.
     *
     * @param value The raw value.
     * @return The encoded value, with spaces as {@code %20}.
     */
    protected static String encode(String value) {
        return URLEncoder.encode(value, StandardCharsets.UTF_8).replace("+", "%20");
    }

    /**
     * Clamps a requested result count to what a platform accepts.
     *
     * @param limit The requested count.
     * @param max   The platform's maximum.
     * @return A count between 1 and the maximum.
     */
    protected static int clamp(int limit, int max) {
        return Math.max(1, Math.min(limit, max));
    }

    /**
     * Rejects a blank argument.
     *
     * @param value The value.
     * @param what  What it is, for the message.
     * @return The stripped value.
     * @throws ProviderException When it is blank.
     */
    protected static String require(String value, String what) {
        if (value == null || value.isBlank()) {
            throw new ProviderException(Reason.INVALID_INPUT, what + " must not be empty.");
        }
        return value.strip();
    }

    /**
     * Runs a call whose argument checks may throw, turning that into a failed future.
     *
     * @param body The call.
     * @param <T>  The future's type.
     * @return The call's future, or a failed one.
     */
    protected static <T> CompletableFuture<T> guarded(Supplier<CompletableFuture<T>> body) {
        try {
            return body.get();
        } catch (ProviderException e) {
            return CompletableFuture.failedFuture(e);
        }
    }
}
