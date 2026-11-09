package io.github.mcseere.mcpackage.common.central;

import io.github.mcseere.mcpackage.api.model.InstalledPackage;
import io.github.mcseere.mcpackage.api.model.PlatformType;
import io.github.mcseere.mcpackage.common.json.Json;
import io.github.mcseere.mcpackage.common.json.JsonNode;
import io.github.mcseere.mcpackage.common.state.PackageStates;

import java.io.IOException;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

/**
 * Keeps the records of what MCPackage installed on the central server
 * ({@code MCEngine/server-expressjs}), used when {@code database.type} is {@code central}.
 *
 * <p>Records live under {@code /api/mcpackage/servers/{serverId}/packages}, one set per game
 * server, so the network has one place listing what every server runs. The server id is this
 * server's own, generated once by {@link ServerId}. Each request carries
 * {@code central_server.token} as a Bearer token and gives up after
 * {@code central_server.timeout_seconds}. Like the state files, nothing but the record is sent —
 * never a platform token.</p>
 */
public final class CentralPackageStates implements PackageStates {

    /**
     * The URL of this server's records, without a query.
     */
    private final String packagesUrl;

    /**
     * The Bearer token matching the central server's {@code SERVER_API_TOKEN}.
     */
    private final String apiToken;

    /**
     * How long one request may take.
     */
    private final Duration timeout;

    /**
     * The HTTP client used to issue requests.
     */
    private final HttpClient httpClient;

    /**
     * Builds the store.
     *
     * @param baseUrl        The base URL of the central server (a trailing slash is stripped).
     * @param apiToken       The Bearer token matching the server's {@code SERVER_API_TOKEN}.
     * @param timeoutSeconds How long one request may take; zero or less falls back to 120 seconds.
     * @param serverId       This game server's id.
     */
    public CentralPackageStates(String baseUrl, String apiToken, int timeoutSeconds, UUID serverId) {
        String url = baseUrl == null ? "" : baseUrl.trim();
        while (url.endsWith("/")) {
            url = url.substring(0, url.length() - 1);
        }
        this.packagesUrl = url + "/api/mcpackage/servers/" + serverId + "/packages";
        this.apiToken = apiToken == null ? "" : apiToken;
        this.timeout = Duration.ofSeconds(timeoutSeconds > 0 ? timeoutSeconds : 120);
        this.httpClient = HttpClient.newBuilder().connectTimeout(this.timeout).build();
    }

    /** {@inheritDoc} */
    @Override
    public List<InstalledPackage> load(PlatformType platform) {
        return list("?platform=" + URLEncoder.encode(platform.id(), StandardCharsets.UTF_8));
    }

    /** {@inheritDoc} */
    @Override
    public List<InstalledPackage> all() {
        return list("");
    }

    /** {@inheritDoc} */
    @Override
    public Optional<InstalledPackage> find(PlatformType platform, String projectId) {
        return load(platform).stream().filter(p -> p.projectId().equalsIgnoreCase(projectId)).findFirst();
    }

    /** {@inheritDoc} */
    @Override
    public void record(InstalledPackage record) {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("platform", record.platform().id());
        body.put("project_id", record.projectId());
        body.put("version_id", record.versionId());
        body.put("version", record.version());
        body.put("file_name", record.fileName());
        body.put("installed_at", record.installedAt());
        HttpResponse<String> response = send(HttpRequest.newBuilder(URI.create(this.packagesUrl))
                .PUT(HttpRequest.BodyPublishers.ofString(Json.write(body), StandardCharsets.UTF_8)), "write");
        expectSuccess(response, "write");
    }

    /** {@inheritDoc} */
    @Override
    public void remove(PlatformType platform, String projectId) {
        // The server matches the project id exactly, so the recorded spelling is sent when there is one.
        String exact = find(platform, projectId).map(InstalledPackage::projectId).orElse(projectId);
        String query = "?platform=" + URLEncoder.encode(platform.id(), StandardCharsets.UTF_8)
                + "&project_id=" + URLEncoder.encode(exact, StandardCharsets.UTF_8);
        HttpResponse<String> response = send(HttpRequest.newBuilder(URI.create(this.packagesUrl + query)).DELETE(), "remove");
        expectSuccess(response, "remove");
    }

    /**
     * Lists records.
     *
     * @param query The query string, empty or starting with {@code ?}.
     * @return The records.
     */
    private List<InstalledPackage> list(String query) {
        HttpResponse<String> response = send(HttpRequest.newBuilder(URI.create(this.packagesUrl + query)).GET(), "read");
        expectSuccess(response, "read");
        List<InstalledPackage> records = new ArrayList<>();
        try {
            for (JsonNode entry : Json.parse(response.body()).get("packages").elements()) {
                Optional<PlatformType> platform = PlatformType.fromId(entry.get("platform").text());
                if (platform.isEmpty()) {
                    // A platform this version does not know; skip it rather than fail.
                    continue;
                }
                records.add(new InstalledPackage(platform.get(), entry.get("project_id").text(),
                        entry.get("version_id").text(), entry.get("version").text(),
                        entry.get("file_name").text(), entry.get("installed_at").text()));
            }
        } catch (IllegalArgumentException e) {
            throw new IllegalStateException("The central server sent unreadable package records: " + e.getMessage(), e);
        }
        return List.copyOf(records);
    }

    /**
     * Issues one request with the token and the timeout.
     *
     * @param builder The request, with its URI and method set.
     * @param action  What is attempted, for the message.
     * @return The response.
     */
    private HttpResponse<String> send(HttpRequest.Builder builder, String action) {
        try {
            return this.httpClient.send(builder
                    .timeout(this.timeout)
                    .header("Content-Type", "application/json")
                    .header("Authorization", "Bearer " + this.apiToken)
                    .build(), HttpResponse.BodyHandlers.ofString());
        } catch (IOException e) {
            throw new IllegalStateException("Could not reach the central server to " + action + " package records: "
                    + e.getMessage(), e);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("Interrupted while asking the central server to " + action + " package records", e);
        }
    }

    /**
     * Fails when the central server refused a request.
     *
     * @param response The response.
     * @param action   What was attempted.
     */
    private static void expectSuccess(HttpResponse<String> response, String action) {
        if (response.statusCode() >= 400) {
            throw new IllegalStateException(String.format(Locale.ROOT,
                    "The central server refused to %s package records: HTTP %d %s",
                    action, response.statusCode(), response.body()));
        }
    }
}
