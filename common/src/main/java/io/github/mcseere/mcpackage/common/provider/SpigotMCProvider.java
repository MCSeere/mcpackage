package io.github.mcseere.mcpackage.common.provider;

import io.github.mcseere.mcpackage.api.ProviderException;
import io.github.mcseere.mcpackage.api.ProviderException.Reason;
import io.github.mcseere.mcpackage.api.model.PackageDependency;
import io.github.mcseere.mcpackage.api.model.PackageFile;
import io.github.mcseere.mcpackage.api.model.PackageInfo;
import io.github.mcseere.mcpackage.api.model.PackageVersion;
import io.github.mcseere.mcpackage.api.model.PlatformType;
import io.github.mcseere.mcpackage.api.model.ProviderSettings;
import io.github.mcseere.mcpackage.common.descriptor.JarDescriptorReader;
import io.github.mcseere.mcpackage.common.http.HttpCall;
import io.github.mcseere.mcpackage.common.http.HttpResult;
import io.github.mcseere.mcpackage.common.http.HttpTransport;
import io.github.mcseere.mcpackage.common.json.JsonNode;

import java.net.URI;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * SpigotMC resources, through the simple API
 * ({@code https://api.spigotmc.org/simple/0.2/index.php}).
 *
 * <p>A project is a numeric resource id. The simple API has no free-text
 * search, so discovery lists one author's resources by numeric author id, and
 * it reports only a resource's current version. SpigotMC has no download API at
 * all: the jar is fetched from the resource's download page, following one link
 * to a {@code .jar} when the page answers with HTML. A resource hosted elsewhere,
 * or a page behind a browser check, fails with a message naming the page so an
 * operator can fetch it by hand. Dependencies are read from the downloaded jar's
 * own descriptor, since SpigotMC publishes none.</p>
 */
public final class SpigotMCProvider extends AbstractHttpProvider {

    /**
     * The SpigotMC website, which serves the downloads.
     */
    private static final String WEB = "https://www.spigotmc.org";

    /**
     * A numeric id.
     */
    private static final Pattern NUMBER = Pattern.compile("\\d+");

    /**
     * A link to a jar in a download page.
     */
    private static final Pattern JAR_LINK = Pattern.compile("href=\"([^\"]+\\.jar[^\"]*)\"", Pattern.CASE_INSENSITIVE);

    /**
     * The file name in a {@code Content-Disposition} header.
     */
    private static final Pattern DISPOSITION = Pattern.compile("filename\\*?=(?:UTF-8'')?\"?([^\";]+)\"?", Pattern.CASE_INSENSITIVE);

    /**
     * Builds the provider.
     *
     * @param transport Sends the requests.
     * @param settings  The base URL; SpigotMC takes no token.
     * @param userAgent The {@code User-Agent} sent with every request.
     */
    public SpigotMCProvider(HttpTransport transport, ProviderSettings settings, String userAgent) {
        super(PlatformType.SPIGOTMC, transport, settings, userAgent);
    }

    @Override
    public CompletableFuture<List<PackageInfo>> search(String query, int limit) {
        return guarded(() -> {
            String author = require(query, "The author id");
            if (!NUMBER.matcher(author).matches()) {
                return failed(Reason.UNSUPPORTED, "SpigotMC discovery lists an author's resources, so it needs the "
                        + "numeric author id (the number in the author's profile URL), not '" + author + "'.");
            }
            int max = clamp(limit, 100);
            return getJson("?action=getResourcesByAuthor&id=" + author, "the resources of author " + author)
                    .thenApply(json -> {
                        List<PackageInfo> found = new ArrayList<>();
                        for (JsonNode resource : json.elements()) {
                            if (found.size() >= max) {
                                break;
                            }
                            found.add(toInfo(resource));
                        }
                        return List.copyOf(found);
                    });
        });
    }

    @Override
    public CompletableFuture<PackageVersion> latestVersion(String projectId) {
        return guarded(() -> {
            String id = resource(projectId);
            return getJson("?action=getResource&id=" + id, "resource " + id).thenApply(json -> {
                if (json.get("id").isMissing()) {
                    throw new ProviderException(Reason.NOT_FOUND, "SpigotMC has no resource " + id + ".");
                }
                String version = json.get("current_version").text();
                String published = json.get("last_update").isMissing() ? json.get("update_date").text() : json.get("last_update").text();
                String fileName = slug(json.get("title").text(), id) + "-" + version + ".jar";
                List<PackageFile> files = List.of(new PackageFile(fileName, WEB + "/resources/" + id + "/download", -1));
                // The simple API has no version ids, so the readable version stands in for one.
                return new PackageVersion(platform(), id, version, version, published, files);
            });
        });
    }

    @Override
    public CompletableFuture<PackageVersion> version(String projectId, String version) {
        return guarded(() -> {
            String wanted = require(version, "The version");
            return latestVersion(projectId).thenApply(current -> {
                if (!current.version().equalsIgnoreCase(wanted)) {
                    throw new ProviderException(Reason.UNSUPPORTED, "SpigotMC only reports a resource's current version ("
                            + current.version() + "), so version " + wanted + " cannot be fetched.");
                }
                return current;
            });
        });
    }

    @Override
    public CompletableFuture<List<PackageDependency>> dependencies(String projectId, String version) {
        return resolve(projectId, version).thenCompose(this::dependenciesFromJar);
    }

    @Override
    protected CompletableFuture<JarPayload> fetchJar(PackageVersion version) {
        String page = WEB + "/resources/" + version.projectId() + "/download";
        String fallbackName = version.jar().map(PackageFile::name).orElse(version.projectId() + ".jar");
        return fetch(HttpCall.get(URI.create(page), browserHeaders()), "the download of resource " + version.projectId())
                .thenCompose(result -> {
                    if (JarDescriptorReader.isJar(result.body())) {
                        return CompletableFuture.completedFuture(new JarPayload(result.body(), fileName(result, fallbackName)));
                    }
                    Matcher link = JAR_LINK.matcher(result.text());
                    if (!link.find()) {
                        return failed(Reason.UNSUPPORTED, "SpigotMC served a web page instead of the jar (an external "
                                + "download or a browser check). Download it by hand from " + page + ".");
                    }
                    URI next = result.finalUri().resolve(link.group(1).replace("&amp;", "&"));
                    return fetch(HttpCall.get(next, browserHeaders()), "the download of resource " + version.projectId())
                            .thenApply(jar -> {
                                if (!JarDescriptorReader.isJar(jar.body())) {
                                    throw new ProviderException(Reason.UNSUPPORTED, "The download linked from " + page
                                            + " is not a jar. Download it by hand.");
                                }
                                return new JarPayload(jar.body(), fileName(jar, fallbackName));
                            });
                });
    }

    /**
     * Converts a resource listing entry.
     *
     * @param resource The resource.
     * @return The project.
     */
    private PackageInfo toInfo(JsonNode resource) {
        String id = resource.get("id").text();
        return new PackageInfo(platform(), id, resource.get("title").text(), resource.get("author").get("username").text(),
                resource.get("tag").text(), WEB + "/resources/" + id, resource.get("stats").get("downloads").asLong(-1));
    }

    /**
     * Builds the headers a download page expects from a browser.
     *
     * @return The headers.
     */
    private Map<String, String> browserHeaders() {
        Map<String, String> headers = headers("application/java-archive,application/octet-stream,text/html;q=0.8,*/*;q=0.5");
        headers.put("User-Agent", "Mozilla/5.0 (compatible; " + headers.get("User-Agent") + ")");
        return headers;
    }

    /**
     * Reads the file name a download answered with.
     *
     * @param result   The download response.
     * @param fallback The name to use when the response names none.
     * @return The file name.
     */
    private static String fileName(HttpResult result, String fallback) {
        return result.header("content-disposition")
                .map(DISPOSITION::matcher)
                .filter(Matcher::find)
                .map(m -> m.group(1))
                .orElseGet(() -> {
                    String path = result.finalUri().getPath();
                    return (path != null && path.toLowerCase(java.util.Locale.ROOT).endsWith(".jar"))
                            ? path.substring(path.lastIndexOf('/') + 1) : fallback;
                });
    }

    /**
     * Turns a resource title into a file-name stem.
     *
     * @param title The title.
     * @param id    The resource id, used when the title has no usable characters.
     * @return The stem.
     */
    private static String slug(String title, String id) {
        String stem = title.replaceAll("[^A-Za-z0-9]+", "-").replaceAll("(^-|-$)", "");
        return stem.isEmpty() ? id : stem;
    }

    /**
     * Validates a numeric resource id.
     *
     * @param projectId The id.
     * @return The id.
     */
    private static String resource(String projectId) {
        String id = require(projectId, "The resource id");
        if (!NUMBER.matcher(id).matches()) {
            throw new ProviderException(Reason.INVALID_INPUT, "A SpigotMC resource is its numeric id, not '" + id + "'.");
        }
        return id;
    }
}
