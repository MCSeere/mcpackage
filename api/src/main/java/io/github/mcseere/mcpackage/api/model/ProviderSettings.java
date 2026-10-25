package io.github.mcseere.mcpackage.api.model;

/**
 * How to reach one platform: its API base URL and the token to send.
 *
 * <p>The token is only ever sent to that platform; it is never logged, shown or
 * handed to an AI.</p>
 *
 * @param baseUrl The API base URL, without a trailing slash.
 * @param token   The authentication token; empty when none is configured.
 */
public record ProviderSettings(String baseUrl, String token) {

    /**
     * Normalizes the fields: a blank base URL is an error, a trailing slash is
     * dropped, and a null token is empty.
     */
    public ProviderSettings {
        if (baseUrl == null || baseUrl.isBlank()) {
            throw new IllegalArgumentException("baseUrl must not be blank");
        }
        baseUrl = baseUrl.strip();
        while (baseUrl.endsWith("/")) {
            baseUrl = baseUrl.substring(0, baseUrl.length() - 1);
        }
        token = Text.orEmpty(token).strip();
    }

    /**
     * Builds the settings a platform uses when nothing is configured.
     *
     * @param platform The platform.
     * @return Its default base URL and no token.
     */
    public static ProviderSettings defaults(PlatformType platform) {
        return new ProviderSettings(platform.defaultBaseUrl(), "");
    }

    /**
     * Reports whether a token is configured.
     *
     * @return True when the token is not empty.
     */
    public boolean hasToken() {
        return !this.token.isEmpty();
    }

    /**
     * Keeps the token out of logs and stack traces.
     *
     * @return The settings with the token masked.
     */
    @Override
    public String toString() {
        return "ProviderSettings[baseUrl=" + this.baseUrl + ", token=" + (hasToken() ? "***" : "") + "]";
    }
}
