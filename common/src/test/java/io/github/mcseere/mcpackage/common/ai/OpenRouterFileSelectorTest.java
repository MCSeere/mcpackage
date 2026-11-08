package io.github.mcseere.mcpackage.common.ai;

import io.github.mcseere.mcpackage.common.FakeTransport;
import io.github.mcseere.mcpackage.common.http.HttpCall;
import io.github.mcseere.mcpackage.common.json.Json;
import io.github.mcseere.mcpackage.common.json.JsonNode;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Proves the selector sends one compact request for every package, reads the
 * model's answer however it is wrapped, and never trusts a file it did not offer.
 */
class OpenRouterFileSelectorTest {

    private static final AiSettings SETTINGS = new AiSettings("https://ai.example/api/v1", "openrouter/free", "sk-test");

    private static final List<FileChoice> CHOICES = List.of(
            new FileChoice("modrinth:econ", "2.0", "", List.of("Econ-Spigot-2.0.jar", "Econ-Paper-2.0.jar", "Econ-Folia-2.0.jar")),
            new FileChoice("github:me/chat", "1.1", "Chat-Paper-1.0.jar", List.of("Chat-Bukkit-1.1.jar", "Chat-Paper-1.1.jar")));

    private static String completion(String content) {
        return Json.write(Map.of("choices", List.of(Map.of("message", Map.of("role", "assistant", "content", content)))));
    }

    private static OpenRouterFileSelector selector(FakeTransport transport, AiSettings settings) {
        return new OpenRouterFileSelector(transport, () -> settings, "Folia 26.3-R0.1-SNAPSHOT", "test-agent");
    }

    @Test
    @DisplayName("Sends every package in one request and keeps only listed files")
    void sendsOneRequestAndReadsTheChoices() {
        FakeTransport transport = new FakeTransport().text("/chat/completions", completion(
                "```json\n{\"choices\":[{\"key\":\"1\",\"file\":\"econ-folia-2.0.jar\"},{\"key\":\"2\",\"file\":\"Made-Up.jar\"}]}\n```"));

        FileSelection selection = selector(transport, SETTINGS).select(CHOICES).join();

        assertEquals(1, transport.calls.size());
        HttpCall call = transport.calls.get(0);
        assertEquals("POST", call.method());
        assertEquals("https://ai.example/api/v1/chat/completions", call.uri().toString());
        assertEquals("Bearer sk-test", call.headers().get("Authorization"));
        JsonNode body = Json.parse(call.body());
        assertEquals("openrouter/free", body.get("model").text());
        JsonNode user = Json.parse(body.get("messages").at(1).get("content").text());
        assertEquals("Folia 26.3-R0.1-SNAPSHOT", user.get("server").text());
        assertEquals(2, user.get("packages").elements().size());
        assertEquals("Chat-Paper-1.0.jar", user.get("packages").at(1).get("installed").text());
        assertTrue(user.get("packages").at(0).get("installed").isMissing());

        assertEquals("Econ-Folia-2.0.jar", selection.file(0));
        assertEquals("", selection.file(1));
        assertEquals("", selection.note());
    }

    @Test
    @DisplayName("Reads a plain key-to-file object wrapped in prose")
    void readsAPlainMapAnswer() {
        FakeTransport transport = new FakeTransport().text("/chat/completions",
                completion("Here you go: {\"1\": \"Econ-Paper-2.0.jar\", \"2\": \"Chat-Paper-1.1.jar\"} Enjoy."));

        FileSelection selection = selector(transport, SETTINGS).select(CHOICES).join();

        assertEquals(List.of("Econ-Paper-2.0.jar", "Chat-Paper-1.1.jar"), selection.files());
    }

    @Test
    @DisplayName("Never calls out without a model and a real key")
    void skipsWithoutSettings() {
        FakeTransport transport = new FakeTransport();

        FileSelection none = selector(transport, new AiSettings("", "openrouter/free", "openrouter_api_key")).select(CHOICES).join();

        assertTrue(transport.calls.isEmpty());
        assertEquals(List.of("", ""), none.files());
        assertFalse(none.note().isEmpty());
    }

    @Test
    @DisplayName("Turns an HTTP error or a non-JSON answer into a note, never a failure")
    void degradesOnBadAnswers() {
        FakeTransport refused = new FakeTransport().answer("/chat/completions", 401, Map.of(), new byte[0]);
        FileSelection error = selector(refused, SETTINGS).select(CHOICES).join();
        assertEquals("the AI answered HTTP 401", error.note());

        FakeTransport chatty = new FakeTransport().text("/chat/completions", completion("I would pick the Paper one."));
        FileSelection prose = selector(chatty, SETTINGS).select(CHOICES).join();
        assertEquals(List.of("", ""), prose.files());
        assertFalse(prose.note().isEmpty());
    }

    @Test
    @DisplayName("Appends the chat completions path only to a base URL")
    void buildsTheEndpoint() {
        assertEquals("https://openrouter.ai/api/v1/chat/completions", new AiSettings(null, "m", "k").endpoint());
        assertEquals("https://x.example/v1/chat/completions", new AiSettings("https://x.example/v1/", "m", "k").endpoint());
        assertEquals("https://x.example/chat/completions", new AiSettings("https://x.example/chat/completions", "m", "k").endpoint());
    }
}
