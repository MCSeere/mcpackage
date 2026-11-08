package io.github.mcseere.mcpackage.common.ai;

import java.util.Locale;

/**
 * The OpenRouter-compatible endpoint, model and key one AI request uses.
 *
 * <p>The platform layer resolves these from the {@code agents} block of
 * {@code config.yml} ({@code agents.text} and {@code agents.token}, where
 * {@code global} means the values MCAgents is configured with) and from
 * MCAgents' {@code openrouter.url}.</p>
 *
 * @param url   The API base URL, or a full chat completions URL; blank for OpenRouter.
 * @param model The text model id.
 * @param token The API key.
 */
public record AiSettings(String url, String model, String token) {

    /**
     * Where requests go when no URL is configured.
     */
    public static final String DEFAULT_URL = "https://openrouter.ai/api/v1";

    /**
     * The key MCAgents ships as a placeholder, meaning no key is set.
     */
    static final String PLACEHOLDER_TOKEN = "openrouter_api_key";

    /**
     * Normalizes the fields so they are never null.
     */
    public AiSettings {
        url = (url == null || url.isBlank()) ? DEFAULT_URL : url.strip();
        model = (model == null) ? "" : model.strip();
        token = (token == null) ? "" : token.strip();
    }

    /**
     * Tells whether a request can be sent: a model and a real key are set.
     *
     * @return True when both are.
     */
    public boolean configured() {
        return !this.model.isEmpty() && !this.token.isEmpty()
                && !this.token.toLowerCase(Locale.ROOT).equals(PLACEHOLDER_TOKEN);
    }

    /**
     * Gets the chat completions URL, adding the path to a base URL.
     *
     * @return The URL requests are posted to.
     */
    public String endpoint() {
        if (this.url.endsWith("/chat/completions")) {
            return this.url;
        }
        return this.url.endsWith("/") ? this.url + "chat/completions" : this.url + "/chat/completions";
    }
}
