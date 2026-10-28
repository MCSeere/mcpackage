package io.github.mcseere.mcpackage.common.provider;

import io.github.mcseere.mcpackage.api.ProviderException;
import io.github.mcseere.mcpackage.api.ProviderException.Reason;
import io.github.mcseere.mcpackage.api.model.PackageDependency;
import io.github.mcseere.mcpackage.api.model.PackageFile;
import io.github.mcseere.mcpackage.api.model.PackageInfo;
import io.github.mcseere.mcpackage.api.model.PackageVersion;
import io.github.mcseere.mcpackage.api.model.PlatformType;
import io.github.mcseere.mcpackage.api.model.ProviderSettings;
import io.github.mcseere.mcpackage.common.descriptor.PluginDescriptorParser;
import io.github.mcseere.mcpackage.common.descriptor.ReadmeDependencyParser;
import io.github.mcseere.mcpackage.common.http.HttpCall;
import io.github.mcseere.mcpackage.common.http.HttpTransport;
import io.github.mcseere.mcpackage.common.json.JsonNode;

import java.net.URI;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.CompletableFuture;
import java.util.function.Supplier;
import java.util.regex.Pattern;

import static io.github.mcseere.mcpackage.common.provider.ProviderCalls.clamp;
import static io.github.mcseere.mcpackage.common.provider.ProviderCalls.encode;
import static io.github.mcseere.mcpackage.common.provider.ProviderCalls.firstPresent;
import static io.github.mcseere.mcpackage.common.provider.ProviderCalls.guarded;
import static io.github.mcseere.mcpackage.common.provider.ProviderCalls.require;

/**
 * GitHub releases ({@code https://api.github.com}).
 *
 * <p>A project is {@code owner/repo}. Discovery searches repositories tagged
 * {@code minecraft-plugin}; a version is a release tag and its files are the
 * release assets, of which a download fetches the one it is told to. Dependencies come from the repository's descriptor at that
 * tag, then the release jar's own descriptor, then the README.</p>
 */
public final class GithubProvider extends AbstractHttpProvider {

    /**
     * What a project id must look like.
     */
    private static final Pattern REPO = Pattern.compile("[A-Za-z0-9_.-]+/[A-Za-z0-9_.-]+");

    /**
     * Where a repository's descriptor is looked for, in order.
     */
    private static final List<String> DESCRIPTOR_PATHS = List.of(
            "src/main/resources/paper-plugin.yml", "src/main/resources/plugin.yml", "paper-plugin.yml", "plugin.yml");

    /**
     * The JSON media type GitHub documents.
     */
    private static final String JSON = "application/vnd.github+json";

    /**
     * Builds the provider.
     *
     * @param transport Sends the requests.
     * @param settings  The base URL and token.
     * @param userAgent The {@code User-Agent} sent with every request.
     */
    public GithubProvider(HttpTransport transport, ProviderSettings settings, String userAgent) {
        super(PlatformType.GITHUB, transport, settings, userAgent);
    }

    @Override
    protected void authenticate(Map<String, String> headers) {
        headers.put("X-GitHub-Api-Version", "2022-11-28");
        if (settings().hasToken()) {
            headers.put("Authorization", "Bearer " + settings().token());
        }
    }

    @Override
    public CompletableFuture<List<PackageInfo>> search(String query, int limit) {
        return guarded(() -> {
            String q = encode(require(query, "The search query")) + "+topic:minecraft-plugin";
            return http().getJson("/search/repositories?q=" + q + "&per_page=" + clamp(limit, 100), "a search for '" + query + "'")
                    .thenApply(json -> {
                        List<PackageInfo> found = new ArrayList<>();
                        for (JsonNode item : json.get("items").elements()) {
                            found.add(new PackageInfo(platform(), item.get("full_name").text(), item.get("name").text(),
                                    item.get("owner").get("login").text(), item.get("description").text(),
                                    item.get("html_url").text(), item.get("stargazers_count").asLong(-1)));
                        }
                        return List.copyOf(found);
                    });
        });
    }

    @Override
    public CompletableFuture<PackageVersion> latestVersion(String projectId) {
        return guarded(() -> {
            String repo = repo(projectId);
            return http().getJson("/repos/" + repo + "/releases/latest", "a latest release of " + repo)
                    .thenApply(json -> toVersion(repo, json));
        });
    }

    @Override
    public CompletableFuture<PackageVersion> version(String projectId, String version) {
        return guarded(() -> {
            String repo = repo(projectId);
            String tag = require(version, "The tag");
            return http().getJson("/repos/" + repo + "/releases/tags/" + encode(tag), "release " + tag + " of " + repo)
                    .thenApply(json -> toVersion(repo, json));
        });
    }

    @Override
    public CompletableFuture<List<PackageDependency>> dependencies(String projectId, String version) {
        return resolve(projectId, version).thenCompose(resolved -> {
            String repo = resolved.projectId();
            String ref = encode(resolved.versionId());
            List<Supplier<CompletableFuture<Optional<List<PackageDependency>>>>> lookups = new ArrayList<>();
            for (String path : DESCRIPTOR_PATHS) {
                lookups.add(() -> raw("/repos/" + repo + "/contents/" + path + "?ref=" + ref, path)
                        .thenApply(text -> text.map(PluginDescriptorParser::parse)));
            }
            if (resolved.jar().isPresent()) {
                lookups.add(() -> dependenciesFromJar(resolved).thenApply(Optional::of));
            }
            lookups.add(() -> raw("/repos/" + repo + "/readme?ref=" + ref, "a README")
                    .thenApply(text -> text.map(ReadmeDependencyParser::parse)));
            return firstPresent(lookups).thenApply(found -> found.orElse(List.of()));
        });
    }

    @Override
    protected CompletableFuture<JarPayload> fetchFile(PackageVersion version, PackageFile file) {
        HttpCall call = HttpCall.get(URI.create(file.url()), http().headers("application/octet-stream"));
        return http().fetch(call, file.name()).thenApply(result -> new JarPayload(result.body(), file.name()));
    }

    /**
     * Fetches a repository file's raw contents.
     *
     * @param pathAndQuery The contents path and query.
     * @param what         What it is, for messages.
     * @return A future completing with the text, or empty when it does not exist.
     */
    private CompletableFuture<Optional<String>> raw(String pathAndQuery, String what) {
        return http().getOptionalText(HttpCall.get(http().api(pathAndQuery), http().headers("application/vnd.github.raw")), what);
    }

    /**
     * Converts a release document.
     *
     * @param repo The repository.
     * @param json The release.
     * @return The version.
     */
    private PackageVersion toVersion(String repo, JsonNode json) {
        List<PackageFile> files = new ArrayList<>();
        for (JsonNode asset : json.get("assets").elements()) {
            // The API asset URL, which answers with the bytes for Accept: application/octet-stream.
            String url = settings().baseUrl() + "/repos/" + repo + "/releases/assets/" + asset.get("id").text();
            files.add(new PackageFile(asset.get("name").text(), url, asset.get("size").asLong(-1)));
        }
        String tag = json.get("tag_name").text();
        return new PackageVersion(platform(), repo, tag, tag, json.get("published_at").text(), files);
    }

    /**
     * Validates an {@code owner/repo} project id.
     *
     * @param projectId The id.
     * @return The id.
     */
    private static String repo(String projectId) {
        String repo = require(projectId, "The repository");
        if (!REPO.matcher(repo).matches()) {
            throw new ProviderException(Reason.INVALID_INPUT,
                    "A GitHub project is written owner/repo, not '" + repo + "'.");
        }
        return repo;
    }
}
