package io.github.mcseere.mcpackage.common.provider;

import io.github.mcseere.mcpackage.api.ProviderException;
import io.github.mcseere.mcpackage.api.ProviderException.Reason;
import io.github.mcseere.mcpackage.api.model.DependencyKind;
import io.github.mcseere.mcpackage.api.model.PackageDependency;
import io.github.mcseere.mcpackage.api.model.PackageFile;
import io.github.mcseere.mcpackage.api.model.PackageInfo;
import io.github.mcseere.mcpackage.api.model.PackageVersion;
import io.github.mcseere.mcpackage.api.model.PlatformType;
import io.github.mcseere.mcpackage.api.model.ProviderSettings;
import io.github.mcseere.mcpackage.common.http.HttpCall;
import io.github.mcseere.mcpackage.common.http.HttpTransport;
import io.github.mcseere.mcpackage.common.json.JsonNode;

import java.net.URI;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.regex.Pattern;

import static io.github.mcseere.mcpackage.common.provider.ProviderCalls.clamp;
import static io.github.mcseere.mcpackage.common.provider.ProviderCalls.encode;
import static io.github.mcseere.mcpackage.common.provider.ProviderCalls.guarded;
import static io.github.mcseere.mcpackage.common.provider.ProviderCalls.require;

/**
 * Hangar, PaperMC's plugin repository ({@code https://hangar.papermc.io/api/v1}).
 *
 * <p>A project is {@code author/slug}. The newest version is the first Hangar
 * lists, its jar is the {@code PAPER} download, and its dependencies are the
 * version's {@code pluginDependencies.PAPER} entries. Hangar reads anonymously;
 * a configured API key is exchanged for a short-lived JWT, which is cached until
 * shortly before it expires.</p>
 */
public final class HangarProvider extends AbstractHttpProvider {

    /**
     * What a project id must look like.
     */
    private static final Pattern PROJECT = Pattern.compile("[A-Za-z0-9_.-]+/[A-Za-z0-9_.-]+");

    /**
     * The platform whose downloads and dependencies are read.
     */
    private static final String PAPER = "PAPER";

    /**
     * Sends the authentication request, which goes through the same transport.
     */
    private final HttpTransport transport;

    /**
     * The cached JWT; null until one is fetched.
     */
    private volatile String jwt;

    /**
     * When the cached JWT stops being used, in epoch milliseconds.
     */
    private volatile long jwtExpiresAt;

    /**
     * Builds the provider.
     *
     * @param transport Sends the requests.
     * @param settings  The base URL and API key.
     * @param userAgent The {@code User-Agent} sent with every request.
     */
    public HangarProvider(HttpTransport transport, ProviderSettings settings, String userAgent) {
        super(PlatformType.HANGAR, transport, settings, userAgent);
        this.transport = transport;
    }

    @Override
    protected void authenticate(Map<String, String> headers) {
        String token = this.jwt;
        if (token != null && System.currentTimeMillis() < this.jwtExpiresAt) {
            headers.put("Authorization", "HangarAuth " + token);
        }
    }

    @Override
    public CompletableFuture<List<PackageInfo>> search(String query, int limit) {
        return guarded(() -> {
            String q = encode(require(query, "The search query"));
            return authenticated(() -> http().getJson("/projects?q=" + q + "&limit=" + clamp(limit, 25), "a search for '" + query + "'"))
                    .thenApply(json -> {
                        List<PackageInfo> found = new ArrayList<>();
                        for (JsonNode project : json.get("result").elements()) {
                            String owner = project.get("namespace").get("owner").text();
                            String slug = project.get("namespace").get("slug").text();
                            found.add(new PackageInfo(platform(), owner + "/" + slug, project.get("name").text(), owner,
                                    project.get("description").text(), "https://hangar.papermc.io/" + owner + "/" + slug,
                                    project.get("stats").get("downloads").asLong(-1)));
                        }
                        return List.copyOf(found);
                    });
        });
    }

    @Override
    public CompletableFuture<PackageVersion> latestVersion(String projectId) {
        return guarded(() -> {
            String project = project(projectId);
            return authenticated(() -> http().getJson("/projects/" + project + "/versions?limit=1&offset=0&platform=" + PAPER,
                    "the versions of " + project)).thenApply(json -> {
                        JsonNode first = json.get("result").at(0);
                        if (first.isMissing()) {
                            throw new ProviderException(Reason.NOT_FOUND, "Hangar project " + project + " has no Paper versions.");
                        }
                        return toVersion(project, first);
                    });
        });
    }

    @Override
    public CompletableFuture<PackageVersion> version(String projectId, String version) {
        return guarded(() -> {
            String project = project(projectId);
            String name = require(version, "The version");
            return authenticated(() -> http().getJson("/projects/" + project + "/versions/" + encode(name),
                    "version " + name + " of " + project)).thenApply(json -> toVersion(project, json));
        });
    }

    @Override
    public CompletableFuture<List<PackageDependency>> dependencies(String projectId, String version) {
        return guarded(() -> {
            String project = project(projectId);
            return resolve(project, version)
                    .thenCompose(resolved -> authenticated(() -> http().getJson("/projects/" + project + "/versions/"
                            + encode(resolved.versionId()), "version " + resolved.version() + " of " + project)))
                    .thenApply(json -> {
                        List<PackageDependency> found = new ArrayList<>();
                        for (JsonNode dependency : json.get("pluginDependencies").get(PAPER).elements()) {
                            String id = dependency.get("projectId").isMissing() ? "" : dependency.get("projectId").text();
                            found.add(new PackageDependency(dependency.get("name").text(), id,
                                    dependency.get("required").asBoolean(true) ? DependencyKind.REQUIRED : DependencyKind.OPTIONAL));
                        }
                        return List.copyOf(found);
                    });
        });
    }

    @Override
    protected CompletableFuture<JarPayload> fetchFile(PackageVersion version, PackageFile file) {
        // A version carries one Paper file, served by the download endpoint, which locate() already matched by name.
        URI uri = http().api("/projects/" + version.projectId() + "/versions/" + encode(version.versionId()) + "/" + PAPER + "/download");
        return authenticated(() -> http().fetch(HttpCall.get(uri, http().headers(null)), file.name()))
                .thenApply(result -> new JarPayload(result.body(), file.name()));
    }

    /**
     * Runs a call after making sure a configured API key has a fresh JWT.
     *
     * @param call The call.
     * @param <T>  The result type.
     * @return The call's future.
     */
    private <T> CompletableFuture<T> authenticated(java.util.function.Supplier<CompletableFuture<T>> call) {
        if (!settings().hasToken() || (this.jwt != null && System.currentTimeMillis() < this.jwtExpiresAt)) {
            return call.get();
        }
        URI uri = http().api("/authenticate?apiKey=" + encode(settings().token()));
        return http().fetch(HttpCall.post(uri, Map.of("User-Agent", http().headers(null).get("User-Agent"))), "an API token")
                .thenCompose(result -> {
                    JsonNode json = http().parseJson(result, "an API token");
                    this.jwt = json.get("token").text();
                    // Renew a minute early so a request never carries an expired token.
                    long lifetime = Math.max(0, json.get("expiresIn").asLong(0) - 60_000);
                    this.jwtExpiresAt = System.currentTimeMillis() + lifetime;
                    return call.get();
                });
    }

    /**
     * Converts a version document.
     *
     * @param project The project.
     * @param json    The version.
     * @return The version.
     */
    private PackageVersion toVersion(String project, JsonNode json) {
        JsonNode paper = json.get("downloads").get(PAPER);
        List<PackageFile> files = new ArrayList<>();
        String fileName = paper.get("fileInfo").get("name").text();
        if (!fileName.isEmpty()) {
            files.add(new PackageFile(fileName, paper.get("downloadUrl").text(), paper.get("fileInfo").get("sizeBytes").asLong(-1)));
        }
        String name = json.get("name").text();
        return new PackageVersion(platform(), project, name, name, json.get("createdAt").text(), files);
    }

    /**
     * Validates an {@code author/slug} project id.
     *
     * @param projectId The id.
     * @return The id.
     */
    private static String project(String projectId) {
        String project = require(projectId, "The project");
        if (!PROJECT.matcher(project).matches()) {
            throw new ProviderException(Reason.INVALID_INPUT, "A Hangar project is written author/slug, not '" + project + "'.");
        }
        return project;
    }
}
