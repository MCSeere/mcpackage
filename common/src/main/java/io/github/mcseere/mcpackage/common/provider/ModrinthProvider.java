package io.github.mcseere.mcpackage.common.provider;

import io.github.mcengine.mclibs.common.http.HttpTransport;
import io.github.mcengine.mclibs.common.json.Json;
import io.github.mcengine.mclibs.common.json.JsonNode;
import io.github.mcseere.mcpackage.api.ProviderException;
import io.github.mcseere.mcpackage.api.ProviderException.Reason;
import io.github.mcseere.mcpackage.api.model.DependencyKind;
import io.github.mcseere.mcpackage.api.model.PackageDependency;
import io.github.mcseere.mcpackage.api.model.PackageFile;
import io.github.mcseere.mcpackage.api.model.PackageInfo;
import io.github.mcseere.mcpackage.api.model.PackageVersion;
import io.github.mcseere.mcpackage.api.model.PlatformType;
import io.github.mcseere.mcpackage.api.model.ProviderSettings;

import java.net.URI;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.CompletableFuture;

import static io.github.mcengine.mclibs.common.http.RestClient.encode;
import static io.github.mcseere.mcpackage.common.provider.ProviderCalls.clamp;
import static io.github.mcseere.mcpackage.common.provider.ProviderCalls.guarded;
import static io.github.mcseere.mcpackage.common.provider.ProviderCalls.require;

/**
 * Modrinth ({@code https://api.modrinth.com/v2}).
 *
 * <p>A project is its slug or id. Discovery is limited to the {@code plugin}
 * project type and versions to the Bukkit-family loaders. The latest version is
 * the first one Modrinth lists whose {@code version_type} is {@code release}, so a
 * beta or alpha is never installed or offered as an update; an exact version is
 * still found whatever its type. Files are listed primary first, and dependencies
 * come from the version's own {@code dependencies} array.</p>
 */
public final class ModrinthProvider extends AbstractHttpProvider {

    /**
     * The loaders a Bukkit-family server can run, as a URL-encoded JSON array.
     */
    private static final String LOADERS = encode("[\"bukkit\",\"spigot\",\"paper\",\"purpur\",\"folia\"]");

    /**
     * The {@code version_type} of a stable version; the others are {@code beta} and {@code alpha}.
     */
    private static final String RELEASE = "release";

    /**
     * Builds the provider.
     *
     * @param transport Sends the requests.
     * @param settings  The base URL and token.
     * @param userAgent The {@code User-Agent} Modrinth requires on every request.
     */
    public ModrinthProvider(HttpTransport transport, ProviderSettings settings, String userAgent) {
        super(PlatformType.MODRINTH, transport, settings, userAgent);
    }

    @Override
    protected void authenticate(Map<String, String> headers) {
        if (settings().hasToken()) {
            headers.put("Authorization", settings().token());
        }
    }

    @Override
    public CompletableFuture<List<PackageInfo>> search(String query, int limit) {
        return guarded(() -> {
            String q = encode(require(query, "The search query"));
            String facets = encode("[[\"project_type:plugin\"]]");
            return http().getJson("/search?query=" + q + "&facets=" + facets + "&limit=" + clamp(limit, 100),
                    "a search for '" + query + "'").thenApply(json -> {
                        List<PackageInfo> found = new ArrayList<>();
                        for (JsonNode hit : json.get("hits").elements()) {
                            String slug = hit.get("slug").text();
                            found.add(new PackageInfo(platform(), slug.isEmpty() ? hit.get("project_id").text() : slug,
                                    hit.get("title").text(), hit.get("author").text(), hit.get("description").text(),
                                    "https://modrinth.com/plugin/" + slug, hit.get("downloads").asLong(-1)));
                        }
                        return List.copyOf(found);
                    });
        });
    }

    @Override
    public CompletableFuture<PackageVersion> latestVersion(String projectId) {
        return guarded(() -> {
            String project = require(projectId, "The project");
            return http().getJson(versionsPath(project), "the versions of " + project).thenApply(json -> {
                List<JsonNode> all = json.elements();
                if (all.isEmpty()) {
                    throw new ProviderException(Reason.NOT_FOUND, "Modrinth project " + project + " has no plugin versions.");
                }
                return all.stream()
                        .filter(ModrinthProvider::isRelease)
                        .findFirst()
                        .map(v -> toVersion(project, v))
                        .orElseThrow(() -> new ProviderException(Reason.NOT_FOUND, "Modrinth project " + project
                                + " has no release version, only " + all.get(0).get("version_type").text() + " builds such as "
                                + all.get(0).get("version_number").text() + "; name that version to install it."));
            });
        });
    }

    @Override
    public CompletableFuture<PackageVersion> version(String projectId, String version) {
        return guarded(() -> {
            String wanted = require(version, "The version");
            return versions(projectId).thenApply(list -> list.stream()
                    .filter(v -> v.version().equalsIgnoreCase(wanted) || v.versionId().equals(wanted))
                    .findFirst()
                    .orElseThrow(() -> new ProviderException(Reason.NOT_FOUND,
                            "Modrinth project " + projectId + " has no version " + wanted + ".")));
        });
    }

    @Override
    public CompletableFuture<List<PackageDependency>> dependencies(String projectId, String version) {
        return resolve(projectId, version)
                .thenCompose(resolved -> http().getJson("/version/" + encode(resolved.versionId()), "version " + resolved.version()))
                .thenCompose(json -> {
                    List<JsonNode> entries = json.get("dependencies").elements();
                    List<String> ids = entries.stream().map(e -> e.get("project_id").text()).filter(s -> !s.isEmpty()).distinct().toList();
                    return titles(ids).thenApply(titles -> {
                        List<PackageDependency> found = new ArrayList<>();
                        for (JsonNode entry : entries) {
                            String id = entry.get("project_id").text();
                            String name = titles.getOrDefault(id, id.isEmpty() ? entry.get("file_name").text() : id);
                            found.add(new PackageDependency(name, id, kind(entry.get("dependency_type").text())));
                        }
                        return List.copyOf(found);
                    });
                });
    }

    @Override
    protected CompletableFuture<JarPayload> fetchFile(PackageVersion version, PackageFile file) {
        // Files are served from Modrinth's CDN, which is outside the base URL and so gets no token.
        return http().get(URI.create(file.url()), null, file.name()).thenApply(result -> new JarPayload(result.body(), file.name()));
    }

    /**
     * Lists a project's plugin versions, newest first.
     *
     * @param projectId The slug or id.
     * @return A future completing with the versions.
     */
    private CompletableFuture<List<PackageVersion>> versions(String projectId) {
        return guarded(() -> {
            String project = require(projectId, "The project");
            return http().getJson(versionsPath(project), "the versions of " + project)
                    .thenApply(json -> json.elements().stream().map(v -> toVersion(project, v)).toList());
        });
    }

    /**
     * The path listing a project's versions for the Bukkit-family loaders.
     *
     * @param project The slug or id.
     * @return The path, relative to the API base.
     */
    private static String versionsPath(String project) {
        return "/project/" + encode(project) + "/version?loaders=" + LOADERS;
    }

    /**
     * Whether a version document is a stable release.
     *
     * @param json The version.
     * @return {@code true} for {@code version_type} {@code release}; a missing type,
     *         which Modrinth never sends, also counts as one.
     */
    private static boolean isRelease(JsonNode json) {
        String type = json.get("version_type").text();
        return type.isEmpty() || RELEASE.equalsIgnoreCase(type);
    }

    /**
     * Looks up project titles in one request.
     *
     * @param ids The project ids.
     * @return A future completing with each id's title; missing ones are left out.
     */
    private CompletableFuture<Map<String, String>> titles(List<String> ids) {
        if (ids.isEmpty()) {
            return CompletableFuture.completedFuture(Map.of());
        }
        return http().getJson("/projects?ids=" + encode(Json.write(ids)), "dependency names")
                .thenApply(json -> {
                    Map<String, String> titles = new HashMap<>();
                    for (JsonNode project : json.elements()) {
                        titles.put(project.get("id").text(), project.get("title").text());
                    }
                    return titles;
                })
                // Names are a nicety: keep the ids when the lookup fails.
                .exceptionally(failure -> Map.of());
    }

    /**
     * Converts a version document, putting the primary file first.
     *
     * @param project The project.
     * @param json    The version.
     * @return The version.
     */
    private PackageVersion toVersion(String project, JsonNode json) {
        List<PackageFile> files = new ArrayList<>();
        for (JsonNode file : json.get("files").elements()) {
            PackageFile entry = new PackageFile(file.get("filename").text(), file.get("url").text(), file.get("size").asLong(-1),
                    hash(file.get("hashes").get("sha512").text()));
            if (file.get("primary").asBoolean(false)) {
                files.add(0, entry);
            } else {
                files.add(entry);
            }
        }
        return new PackageVersion(platform(), project, json.get("id").text(), json.get("version_number").text(),
                json.get("date_published").text(), files);
    }

    /**
     * Names the checksum Modrinth lists.
     *
     * @param sha512 The hexadecimal text; empty when it lists none.
     * @return The checksum with its algorithm.
     */
    private static String hash(String sha512) {
        return sha512.isEmpty() ? "" : "sha512:" + sha512;
    }

    /**
     * Maps Modrinth's dependency type.
     *
     * @param type {@code required}, {@code optional}, {@code incompatible} or {@code embedded}.
     * @return The kind.
     */
    private static DependencyKind kind(String type) {
        return switch (type.toLowerCase(Locale.ROOT)) {
            case "optional" -> DependencyKind.OPTIONAL;
            case "incompatible" -> DependencyKind.INCOMPATIBLE;
            case "embedded" -> DependencyKind.EMBEDDED;
            default -> DependencyKind.REQUIRED;
        };
    }
}
