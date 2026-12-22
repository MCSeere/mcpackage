package io.github.mcseere.mcpackage.common.provider;

import io.github.mcseere.mcpackage.common.http.HttpCall;
import io.github.mcseere.mcpackage.common.json.JsonNode;

import java.net.URI;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.function.Supplier;

/**
 * Hangar's sign-in. Hangar reads anonymously; a configured API key is exchanged
 * for a short-lived JWT, which is cached until shortly before it expires.
 */
final class HangarAuth {

    /**
     * Sends the sign-in request.
     */
    private final ProviderRequests http;

    /**
     * The API key; empty for none.
     */
    private final String apiKey;

    /**
     * The cached JWT; null until one is fetched.
     */
    private volatile String jwt;

    /**
     * When the cached JWT stops being used, in epoch milliseconds.
     */
    private volatile long jwtExpiresAt;

    /**
     * Builds the sign-in.
     *
     * @param http   Sends the sign-in request.
     * @param apiKey The API key; empty for none.
     */
    HangarAuth(ProviderRequests http, String apiKey) {
        this.http = http;
        this.apiKey = apiKey;
    }

    /**
     * Adds the JWT to a request, when there is a fresh one.
     *
     * @param headers The headers to add to.
     */
    void addTo(Map<String, String> headers) {
        if (isFresh()) {
            headers.put("Authorization", "HangarAuth " + this.jwt);
        }
    }

    /**
     * Runs a call after making sure a configured API key has a fresh JWT.
     *
     * @param call The call.
     * @param <T>  The result type.
     * @return The call's future.
     */
    <T> CompletableFuture<T> with(Supplier<CompletableFuture<T>> call) {
        if (this.apiKey.isEmpty() || isFresh()) {
            return call.get();
        }
        URI uri = this.http.api("/authenticate?apiKey=" + ProviderCalls.encode(this.apiKey));
        return this.http.fetch(HttpCall.post(uri, Map.of("User-Agent", this.http.headers(null).get("User-Agent"))), "an API token")
                .thenCompose(result -> {
                    JsonNode json = this.http.parseJson(result, "an API token");
                    this.jwt = json.get("token").text();
                    // Renew a minute early so a request never carries an expired token.
                    long lifetime = Math.max(0, json.get("expiresIn").asLong(0) - 60_000);
                    this.jwtExpiresAt = System.currentTimeMillis() + lifetime;
                    return call.get();
                });
    }

    /** {@return whether a JWT is cached and not about to expire} */
    private boolean isFresh() {
        return this.jwt != null && System.currentTimeMillis() < this.jwtExpiresAt;
    }
}
