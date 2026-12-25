package io.github.mcseere.mcpackage.common.central;

import com.google.gson.JsonObject;
import io.github.mcengine.mclibs.common.central.CentralHttpClient;
import io.github.mcengine.mclibs.common.json.Json;
import io.github.mcengine.mclibs.common.json.JsonNode;
import io.github.mcseere.mcpackage.api.model.InstalledPackage;
import io.github.mcseere.mcpackage.api.model.PlatformType;
import io.github.mcseere.mcpackage.common.state.PackageStates;

import java.net.URLEncoder;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.ExecutionException;

/**
 * Keeps the records of what MCPackage installed on the central server
 * ({@code MCEngine/server-axum}), used when {@code database.type} is {@code central}.
 *
 * <p>Records live under {@code /api/mcpackage/servers/{serverId}/packages}, one set per game
 * server, so the network has one place listing what every server runs. The server id is this
 * server's own, generated once by {@link ServerId}. An issued
 * {@code central_server.token} signs each request, and a request gives up after
 * {@code central_server.timeout_seconds}. Like the state files, nothing but the record is sent —
 * never a platform token.</p>
 */
public final class CentralPackageStates implements PackageStates {

    /**
     * The path of this server's records, without a query.
     */
    private final String path;

    /**
     * The client of the central server.
     */
    private final CentralHttpClient client;

    /**
     * Builds the store.
     *
     * @param baseUrl        The base URL of the central server.
     * @param apiToken       A key the central server issued, or its master key.
     * @param timeoutSeconds How long one request may take; zero or less falls back to 120 seconds.
     * @param serverId       This game server's id.
     * @throws IllegalArgumentException When the base URL is not https, except http to this machine.
     */
    public CentralPackageStates(String baseUrl, String apiToken, int timeoutSeconds, UUID serverId) {
        this.path = "/api/mcpackage/servers/" + serverId + "/packages";
        this.client = new CentralHttpClient(baseUrl, apiToken, Duration.ofSeconds(timeoutSeconds > 0 ? timeoutSeconds : 120));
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
    public void record(InstalledPackage record) {
        JsonObject body = new JsonObject();
        body.addProperty("platform", record.platform().id());
        body.addProperty("project_id", record.projectId());
        body.addProperty("version_id", record.versionId());
        body.addProperty("version", record.version());
        body.addProperty("file_name", record.fileName());
        body.addProperty("installed_at", record.installedAt());
        send("PUT", "", body, "write");
    }

    /** {@inheritDoc} */
    @Override
    public void remove(PlatformType platform, String projectId) {
        // The server matches the project id exactly, so the recorded spelling is sent when there is one.
        String exact = find(platform, projectId).map(InstalledPackage::projectId).orElse(projectId);
        String query = "?platform=" + URLEncoder.encode(platform.id(), StandardCharsets.UTF_8)
                + "&project_id=" + URLEncoder.encode(exact, StandardCharsets.UTF_8);
        send("DELETE", query, null, "remove");
    }

    /**
     * Lists records.
     *
     * @param query The query string, empty or starting with {@code ?}.
     * @return The records.
     */
    private List<InstalledPackage> list(String query) {
        String response = send("GET", query, null, "read");
        List<InstalledPackage> records = new ArrayList<>();
        try {
            for (JsonNode entry : Json.parse(response).get("packages").elements()) {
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
     * Issues one request and waits for its answer.
     *
     * @param method The HTTP method.
     * @param query  The query string, empty or starting with {@code ?}.
     * @param body   The JSON body; null for none.
     * @param action What is attempted, for the message.
     * @return The body of the answer.
     */
    private String send(String method, String query, JsonObject body, String action) {
        HttpResponse<String> response;
        try {
            response = this.client.send(method, this.path + query, body).get();
        } catch (ExecutionException e) {
            throw new IllegalStateException("Could not reach the central server to " + action + " package records: "
                    + e.getCause().getMessage(), e.getCause());
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("Interrupted while asking the central server to " + action + " package records", e);
        }
        if (response.statusCode() / 100 != 2) {
            throw new IllegalStateException(String.format(Locale.ROOT,
                    "The central server refused to %s package records: HTTP %d %s",
                    action, response.statusCode(), response.body()));
        }
        return response.body();
    }
}
