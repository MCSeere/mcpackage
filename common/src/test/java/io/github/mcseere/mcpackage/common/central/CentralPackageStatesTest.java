package io.github.mcseere.mcpackage.common.central;

import com.sun.net.httpserver.HttpServer;
import io.github.mcseere.mcpackage.api.model.InstalledPackage;
import io.github.mcseere.mcpackage.api.model.PlatformType;
import io.github.mcseere.mcpackage.common.json.Json;
import io.github.mcseere.mcpackage.common.json.JsonNode;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Runs {@link CentralPackageStates} against a local HTTP stub of the central server's
 * {@code /api/mcpackage/servers/:serverId/packages} routes, and checks {@link ServerId}.
 */
class CentralPackageStatesTest {

    /** The stub central server. */
    private HttpServer server;

    /** Records the stub keeps, in the server's snake_case shape. */
    private final List<Map<String, Object>> rows = new ArrayList<>();

    /** The last request path and query. */
    private volatile String lastTarget;

    /** A status forced on every request, or 0. */
    private volatile int forced;

    private final UUID serverId = UUID.randomUUID();

    @BeforeEach
    void start() throws IOException {
        server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        server.createContext("/api/mcpackage/servers/" + serverId + "/packages", exchange -> {
            lastTarget = exchange.getRequestURI().toString();
            int status;
            String body = "";
            if (forced != 0) {
                status = forced;
            } else if ("DELETE".equals(exchange.getRequestMethod())) {
                Map<String, String> query = new LinkedHashMap<>();
                for (String pair : exchange.getRequestURI().getQuery().split("&")) {
                    String[] kv = pair.split("=", 2);
                    query.put(kv[0], java.net.URLDecoder.decode(kv[1], StandardCharsets.UTF_8));
                }
                synchronized (rows) {
                    rows.removeIf(r -> r.get("platform").equals(query.get("platform")) && r.get("project_id").equals(query.get("project_id")));
                }
                status = 204;
            } else if ("PUT".equals(exchange.getRequestMethod())) {
                JsonNode sent = Json.parse(new String(exchange.getRequestBody().readAllBytes(), StandardCharsets.UTF_8));
                Map<String, Object> row = new LinkedHashMap<>();
                for (String key : sent.keys()) {
                    row.put(key, sent.get(key).text());
                }
                synchronized (rows) {
                    rows.removeIf(r -> r.get("platform").equals(row.get("platform")) && r.get("project_id").equals(row.get("project_id")));
                    rows.add(row);
                }
                status = 204;
            } else {
                String query = exchange.getRequestURI().getQuery();
                List<Map<String, Object>> out = new ArrayList<>();
                synchronized (rows) {
                    for (Map<String, Object> r : rows) {
                        if (query == null || query.equals("platform=" + r.get("platform"))) {
                            out.add(r);
                        }
                    }
                }
                body = Json.write(Map.of("packages", out));
                status = 200;
            }
            byte[] bytes = body.getBytes(StandardCharsets.UTF_8);
            exchange.sendResponseHeaders(status, bytes.length == 0 ? -1 : bytes.length);
            if (bytes.length > 0) {
                try (OutputStream out = exchange.getResponseBody()) {
                    out.write(bytes);
                }
            }
            exchange.close();
        });
        server.start();
    }

    @AfterEach
    void stop() {
        server.stop(0);
    }

    private CentralPackageStates store() {
        return new CentralPackageStates("http://127.0.0.1:" + server.getAddress().getPort(), "t", 5, serverId);
    }

    @Test
    @DisplayName("Records, replaces and reads packages per platform")
    void recordsAndReads() {
        PlatformType first = PlatformType.values()[0];
        PlatformType second = PlatformType.values()[1];
        store().record(new InstalledPackage(first, "LuckPerms", "v1", "1.0", "LuckPerms.jar", "2026-10-27T00:00:00Z"));
        store().record(new InstalledPackage(first, "LuckPerms", "v2", "2.0", "LuckPerms.jar", "2026-10-27T01:00:00Z"));
        store().record(new InstalledPackage(second, "Vault", "", "1.7", "Vault.jar", ""));

        assertEquals(2, store().all().size());
        assertEquals("2.0", store().find(first, "luckperms").orElseThrow().version());
        assertEquals(1, store().load(second).size());
        assertEquals("?platform=" + second.id(), lastTarget.substring(lastTarget.indexOf('?')));
    }

    @Test
    @DisplayName("Removes one record by its recorded project id, slashes included")
    void removes() {
        store().record(new InstalledPackage(PlatformType.GITHUB, "MCPaimon/MCAgents", "v1", "1.0", "MCAgents.jar", ""));
        store().record(new InstalledPackage(PlatformType.MODRINTH, "vault", "", "1.7", "Vault.jar", ""));

        store().remove(PlatformType.GITHUB, "mcpaimon/mcagents");

        assertTrue(store().find(PlatformType.GITHUB, "MCPaimon/MCAgents").isEmpty());
        assertEquals(1, store().all().size());
        store().remove(PlatformType.GITHUB, "mcpaimon/mcagents");
    }

    @Test
    @DisplayName("A refused request is reported as an IllegalStateException")
    void refusalFails() {
        forced = 401;
        assertThrows(IllegalStateException.class, () -> store().all());
    }

    @Test
    @DisplayName("The server id is generated once and then reused")
    void serverIdIsStable(@TempDir Path dir) throws IOException {
        UUID first = ServerId.load(dir);
        assertEquals(first, ServerId.load(dir));
        assertTrue(Files.readString(dir.resolve(ServerId.FILE)).contains(first.toString()));

        Files.writeString(dir.resolve(ServerId.FILE), "not a uuid");
        UUID replaced = ServerId.load(dir);
        assertEquals(replaced, ServerId.load(dir));
    }
}
