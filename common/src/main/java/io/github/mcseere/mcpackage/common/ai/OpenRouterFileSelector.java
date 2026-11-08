package io.github.mcseere.mcpackage.common.ai;

import io.github.mcseere.mcpackage.common.Failures;
import io.github.mcseere.mcpackage.common.http.HttpCall;
import io.github.mcseere.mcpackage.common.http.HttpResult;
import io.github.mcseere.mcpackage.common.http.HttpTransport;
import io.github.mcseere.mcpackage.common.json.Json;
import io.github.mcseere.mcpackage.common.json.JsonNode;

import java.net.URI;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.function.Supplier;

/**
 * Asks an OpenRouter-compatible chat completions API which file each package
 * downloads.
 *
 * <p>Every package of a run goes into one request, as compact JSON naming the
 * server type and each package's files, so an update of many plugins costs one
 * call. The model is told to answer with JSON only; a reply wrapped in a code
 * fence or prose is read from its first {@code {} to its last {@code }}, and a
 * file the package did not list is ignored. The settings are read on every
 * call, so a key set in MCAgents after this plugin enabled is picked up.</p>
 */
public final class OpenRouterFileSelector implements FileSelector {

    /**
     * What the model is told to do, kept short because it is sent every time.
     */
    static final String SYSTEM_PROMPT = "You choose plugin jar files for a Minecraft server. For each package pick "
            + "exactly one file from its \"files\" that runs on the given server: match the server type (Folia, "
            + "Paper, Spigot/Bukkit) and Minecraft version; never pick sources, javadoc, api-only or dev jars, or "
            + "builds for Fabric, Forge, NeoForge, Velocity, BungeeCord or Waterfall; when \"installed\" is given, "
            + "prefer the file named like it. Reply with JSON only: {\"choices\":[{\"key\":\"<key>\",\"file\":\"<file>\"}]}";

    /**
     * Sends the request.
     */
    private final HttpTransport transport;

    /**
     * The endpoint, model and key, read per call.
     */
    private final Supplier<AiSettings> settings;

    /**
     * The server the files must run on, such as {@code Paper 26.3-R0.1-SNAPSHOT}.
     */
    private final String serverType;

    /**
     * The User-Agent header sent with the request.
     */
    private final String userAgent;

    /**
     * Builds the selector.
     *
     * @param transport  Sends the request.
     * @param settings   The endpoint, model and key, read per call.
     * @param serverType The server the files must run on.
     * @param userAgent  The User-Agent header sent with the request.
     */
    public OpenRouterFileSelector(HttpTransport transport, Supplier<AiSettings> settings, String serverType,
                                  String userAgent) {
        this.transport = transport;
        this.settings = settings;
        this.serverType = serverType;
        this.userAgent = userAgent;
    }

    @Override
    public CompletableFuture<FileSelection> select(List<FileChoice> choices) {
        if (choices.isEmpty()) {
            return CompletableFuture.completedFuture(FileSelection.none(0, ""));
        }
        AiSettings current;
        try {
            current = this.settings.get();
        } catch (RuntimeException e) {
            return CompletableFuture.completedFuture(FileSelection.none(choices.size(),
                    "the AI settings could not be read: " + Failures.message(e)));
        }
        if (!current.configured()) {
            return CompletableFuture.completedFuture(FileSelection.none(choices.size(),
                    "no AI model and key are configured (agents.text and agents.token)"));
        }
        CompletableFuture<HttpResult> sent;
        try {
            sent = this.transport.send(call(current, choices));
        } catch (RuntimeException e) {
            sent = CompletableFuture.failedFuture(e);
        }
        return sent.handle((result, failure) -> {
            if (failure != null) {
                return FileSelection.none(choices.size(), "the AI request failed: " + Failures.message(failure));
            }
            if (!result.isSuccess()) {
                return FileSelection.none(choices.size(), "the AI answered HTTP " + result.status());
            }
            return read(result.text(), choices);
        });
    }

    /**
     * Builds the chat completions request.
     *
     * @param current The endpoint, model and key.
     * @param choices The packages.
     * @return The request.
     */
    HttpCall call(AiSettings current, List<FileChoice> choices) {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("model", current.model());
        body.put("temperature", 0);
        // Room for one short line per package, plus headroom for models that think first.
        body.put("max_tokens", 256 + 64 * choices.size());
        body.put("messages", List.of(message("system", SYSTEM_PROMPT), message("user", prompt(choices))));
        Map<String, String> headers = new LinkedHashMap<>();
        headers.put("Authorization", "Bearer " + current.token());
        headers.put("Content-Type", "application/json");
        headers.put("Accept", "application/json");
        headers.put("User-Agent", this.userAgent);
        headers.put("X-Title", "MCPackage");
        return new HttpCall("POST", URI.create(current.endpoint()), headers, Json.write(body));
    }

    /**
     * Writes the user message: the server and each package, keyed by position.
     *
     * @param choices The packages.
     * @return The compact JSON text.
     */
    String prompt(List<FileChoice> choices) {
        List<Object> packages = new ArrayList<>();
        for (int i = 0; i < choices.size(); i++) {
            FileChoice choice = choices.get(i);
            Map<String, Object> entry = new LinkedHashMap<>();
            entry.put("key", String.valueOf(i + 1));
            entry.put("project", choice.project());
            entry.put("version", choice.version());
            if (!choice.installedFile().isEmpty()) {
                entry.put("installed", choice.installedFile());
            }
            entry.put("files", choice.files());
            packages.add(entry);
        }
        Map<String, Object> user = new LinkedHashMap<>();
        user.put("server", this.serverType);
        user.put("packages", packages);
        return Json.write(user);
    }

    /**
     * Reads the model's answer.
     *
     * @param responseText The chat completions response body.
     * @param choices      The packages asked about.
     * @return The files chosen, with a note when nothing usable came back.
     */
    static FileSelection read(String responseText, List<FileChoice> choices) {
        String content;
        try {
            JsonNode message = Json.parse(responseText).get("choices").at(0).get("message");
            content = message.get("content").text();
        } catch (IllegalArgumentException e) {
            return FileSelection.none(choices.size(), "the AI sent unreadable JSON");
        }
        JsonNode answer = answer(content);
        if (answer == null) {
            return FileSelection.none(choices.size(), "the AI did not answer with JSON");
        }
        List<String> files = new ArrayList<>(Collections.nCopies(choices.size(), ""));
        int found = 0;
        for (JsonNode item : answer.get("choices").elements()) {
            int index = index(item.get("key").text(), choices.size());
            if (index >= 0) {
                String file = choices.get(index).match(item.get("file").text());
                if (!file.isEmpty()) {
                    files.set(index, file);
                    found++;
                }
            }
        }
        // A model that answers {"1": "file.jar"} instead of the asked shape is read too.
        for (String key : answer.keys()) {
            int index = index(key, choices.size());
            if (index >= 0 && files.get(index).isEmpty()) {
                String file = choices.get(index).match(answer.get(key).text());
                if (!file.isEmpty()) {
                    files.set(index, file);
                    found++;
                }
            }
        }
        return new FileSelection(files, found == 0 ? "the AI chose no listed file" : "");
    }

    /**
     * Finds the JSON object in a reply that may be fenced or wrapped in prose.
     *
     * @param content The message content.
     * @return The object, or null when there is none.
     */
    static JsonNode answer(String content) {
        int start = content.indexOf('{');
        int end = content.lastIndexOf('}');
        if (start < 0 || end <= start) {
            return null;
        }
        try {
            JsonNode node = Json.parse(content.substring(start, end + 1));
            return node.isObject() ? node : null;
        } catch (IllegalArgumentException e) {
            return null;
        }
    }

    /**
     * Turns a one-based key back into a position.
     *
     * @param key   The key.
     * @param count How many packages were asked about.
     * @return The position, or -1 when the key names none.
     */
    private static int index(String key, int count) {
        try {
            int index = Integer.parseInt(key.strip()) - 1;
            return (index >= 0 && index < count) ? index : -1;
        } catch (NumberFormatException e) {
            return -1;
        }
    }

    /**
     * Builds one chat message.
     *
     * @param role    The role.
     * @param content The text.
     * @return The message.
     */
    private static Map<String, Object> message(String role, String content) {
        Map<String, Object> message = new LinkedHashMap<>();
        message.put("role", role);
        message.put("content", content);
        return message;
    }
}
