package io.github.mcseere.mcpackage.common.provider;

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

import static io.github.mcseere.mcpackage.common.provider.ProviderCalls.clamp;
import static io.github.mcseere.mcpackage.common.provider.ProviderCalls.encode;
import static io.github.mcseere.mcpackage.common.provider.ProviderCalls.firstPresent;
import static io.github.mcseere.mcpackage.common.provider.ProviderCalls.guarded;
import static io.github.mcseere.mcpackage.common.provider.ProviderCalls.require;

/**
 * GitLab releases ({@code https://gitlab.com/api/v4}).
 *
 * <p>A project is its numeric id or its {@code group/project} path. Discovery
 * uses the global search when a token is configured, since GitLab requires one
 * for it, and the public project listing otherwise. A version is a release tag
 * and its jar is the first {@code .jar} release link, downloaded through
 * {@code /releases/{tag}/downloads/{asset_path}} when the link has one.</p>
 */
public final class GitlabProvider extends AbstractHttpProvider {

    /**
     * Where a repository's descriptor is looked for, in order.
     */
    private static final List<String> DESCRIPTOR_PATHS = List.of(
            "src/main/resources/paper-plugin.yml", "src/main/resources/plugin.yml", "paper-plugin.yml", "plugin.yml");

    /**
     * The marker before an asset path in a release link's direct URL.
     */
    private static final String DOWNLOADS = "/downloads/";

    /**
     * Builds the provider.
     *
     * @param transport Sends the requests.
     * @param settings  The base URL and token.
     * @param userAgent The {@code User-Agent} sent with every request.
     */
    public GitlabProvider(HttpTransport transport, ProviderSettings settings, String userAgent) {
        super(PlatformType.GITLAB, transport, settings, userAgent);
    }

    @Override
    protected void authenticate(Map<String, String> headers) {
        if (settings().hasToken()) {
            headers.put("PRIVATE-TOKEN", settings().token());
        }
    }

    @Override
    public CompletableFuture<List<PackageInfo>> search(String query, int limit) {
        return guarded(() -> {
            String q = encode(require(query, "The search query"));
            int perPage = clamp(limit, 100);
            String path = settings().hasToken()
                    ? "/search?scope=projects&search=" + q + "&per_page=" + perPage
                    : "/projects?search=" + q + "&order_by=star_count&per_page=" + perPage;
            return http().getJson(path, "a search for '" + query + "'").thenApply(json -> {
                List<PackageInfo> found = new ArrayList<>();
                for (JsonNode item : json.elements()) {
                    found.add(new PackageInfo(platform(), item.get("path_with_namespace").text(), item.get("name").text(),
                            item.get("namespace").get("name").text(), item.get("description").text(),
                            item.get("web_url").text(), item.get("star_count").asLong(-1)));
                }
                return List.copyOf(found);
            });
        });
    }

    @Override
    public CompletableFuture<PackageVersion> latestVersion(String projectId) {
        return guarded(() -> {
            String project = require(projectId, "The project");
            return http().getJson("/projects/" + encode(project) + "/releases/permalink/latest", "a latest release of " + project)
                    .thenApply(json -> toVersion(project, json));
        });
    }

    @Override
    public CompletableFuture<PackageVersion> version(String projectId, String version) {
        return guarded(() -> {
            String project = require(projectId, "The project");
            String tag = require(version, "The tag");
            return http().getJson("/projects/" + encode(project) + "/releases/" + encode(tag), "release " + tag + " of " + project)
                    .thenApply(json -> toVersion(project, json));
        });
    }

    @Override
    public CompletableFuture<List<PackageDependency>> dependencies(String projectId, String version) {
        return resolve(projectId, version).thenCompose(resolved -> {
            String base = "/projects/" + encode(resolved.projectId()) + "/repository/files/";
            String ref = "?ref=" + encode(resolved.versionId());
            List<Supplier<CompletableFuture<Optional<List<PackageDependency>>>>> lookups = new ArrayList<>();
            for (String path : DESCRIPTOR_PATHS) {
                lookups.add(() -> raw(base + encode(path) + "/raw" + ref, path)
                        .thenApply(text -> text.map(PluginDescriptorParser::parse)));
            }
            if (resolved.jar().isPresent()) {
                lookups.add(() -> dependenciesFromJar(resolved).thenApply(Optional::of));
            }
            lookups.add(() -> raw(base + encode("README.md") + "/raw" + ref, "a README")
                    .thenApply(text -> text.map(ReadmeDependencyParser::parse)));
            return firstPresent(lookups).thenApply(found -> found.orElse(List.of()));
        });
    }

    @Override
    protected CompletableFuture<JarPayload> fetchFile(PackageVersion version, PackageFile file) {
        HttpCall call = HttpCall.get(URI.create(file.url()), http().headers(null));
        return http().fetch(call, file.name()).thenApply(result -> new JarPayload(result.body(), file.name()));
    }

    /**
     * Fetches a repository file's raw contents.
     *
     * @param pathAndQuery The files path and query.
     * @param what         What it is, for messages.
     * @return A future completing with the text, or empty when it does not exist.
     */
    private CompletableFuture<Optional<String>> raw(String pathAndQuery, String what) {
        return http().getOptionalText(HttpCall.get(http().api(pathAndQuery), http().headers(null)), what);
    }

    /**
     * Converts a release document, pointing each link with an asset path at the
     * API's release download endpoint.
     *
     * @param project The project.
     * @param json    The release.
     * @return The version.
     */
    private PackageVersion toVersion(String project, JsonNode json) {
        String tag = json.get("tag_name").text();
        List<PackageFile> files = new ArrayList<>();
        for (JsonNode link : json.get("assets").get("links").elements()) {
            String direct = link.get("direct_asset_url").text();
            int marker = direct.indexOf(DOWNLOADS);
            String url = (marker >= 0)
                    ? settings().baseUrl() + "/projects/" + encode(project) + "/releases/" + encode(tag)
                            + DOWNLOADS + direct.substring(marker + DOWNLOADS.length())
                    : link.get("url").text();
            String name = link.get("name").text();
            if (!name.toLowerCase(java.util.Locale.ROOT).endsWith(".jar") && url.toLowerCase(java.util.Locale.ROOT).endsWith(".jar")) {
                name = url.substring(url.lastIndexOf('/') + 1);
            }
            files.add(new PackageFile(name, url, -1));
        }
        return new PackageVersion(platform(), project, tag, tag, json.get("released_at").text(), files);
    }
}
