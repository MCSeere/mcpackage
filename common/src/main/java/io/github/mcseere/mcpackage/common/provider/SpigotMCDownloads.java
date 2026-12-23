package io.github.mcseere.mcpackage.common.provider;

import io.github.mcengine.mclibs.common.http.HttpResult;
import io.github.mcengine.mclibs.common.http.HttpTransport;
import io.github.mcengine.mclibs.common.http.RestClient;
import io.github.mcseere.mcpackage.api.ProviderException;
import io.github.mcseere.mcpackage.api.ProviderException.Reason;
import io.github.mcseere.mcpackage.api.model.PackageFile;
import io.github.mcseere.mcpackage.api.model.PackageVersion;
import io.github.mcseere.mcpackage.common.descriptor.JarDescriptorReader;
import io.github.mcseere.mcpackage.common.provider.AbstractProvider.JarPayload;

import java.net.URI;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Fetches a SpigotMC jar from the resource's download page, which is all
 * SpigotMC offers: when the page answers with HTML, one link to a {@code .jar}
 * is followed. A resource hosted elsewhere, or a page behind a browser check,
 * fails with a message naming the page so an operator can fetch it by hand.
 */
final class SpigotMCDownloads {

    /**
     * A link to a jar in a download page.
     */
    private static final Pattern JAR_LINK = Pattern.compile("href=\"([^\"]+\\.jar[^\"]*)\"", Pattern.CASE_INSENSITIVE);

    /**
     * The file name in a {@code Content-Disposition} header.
     */
    private static final Pattern DISPOSITION = Pattern.compile("filename\\*?=(?:UTF-8'')?\"?([^\";]+)\"?", Pattern.CASE_INSENSITIVE);

    /**
     * What the pages may answer with: the jar, or a page linking it.
     */
    private static final String ACCEPT = "application/java-archive,application/octet-stream,text/html;q=0.8,*/*;q=0.5";

    /**
     * Sends the requests, as a browser would.
     */
    private final ProviderRequests http;

    /**
     * Builds the downloader.
     *
     * @param name      The platform's display name, for messages.
     * @param website   The website that serves the pages.
     * @param transport Sends the requests.
     * @param userAgent The plugin's {@code User-Agent}.
     */
    SpigotMCDownloads(String name, String website, HttpTransport transport, String userAgent) {
        this.http = new ProviderRequests(name,
                new RestClient(transport, website, "Mozilla/5.0 (compatible; " + userAgent + ")", Map::of));
    }

    /**
     * Fetches a version's jar from its download page.
     *
     * @param version The version.
     * @param file    The file, whose URL is the download page.
     * @return A future completing with the jar's bytes and file name.
     */
    CompletableFuture<JarPayload> fetch(PackageVersion version, PackageFile file) {
        String page = file.url();
        String fallbackName = file.name();
        return this.http.get(URI.create(page), ACCEPT, "the download of resource " + version.projectId())
                .thenCompose(result -> {
                    if (JarDescriptorReader.isJar(result.body())) {
                        return CompletableFuture.completedFuture(new JarPayload(result.body(), fileName(result, fallbackName)));
                    }
                    Matcher link = JAR_LINK.matcher(result.text());
                    if (!link.find()) {
                        return ProviderCalls.failed(Reason.UNSUPPORTED, "SpigotMC served a web page instead of the jar (an external "
                                + "download or a browser check). Download it by hand from " + page + ".");
                    }
                    URI next = result.finalUri().resolve(link.group(1).replace("&amp;", "&"));
                    return this.http.get(next, ACCEPT, "the download of resource " + version.projectId())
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
                    return (path != null && path.toLowerCase(Locale.ROOT).endsWith(".jar"))
                            ? path.substring(path.lastIndexOf('/') + 1) : fallback;
                });
    }
}
