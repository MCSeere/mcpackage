package io.github.mcseere.mcpackage.common.provider;

import io.github.mcengine.mclibs.common.http.HttpResult;
import io.github.mcengine.mclibs.common.http.RestClient;
import io.github.mcengine.mclibs.common.json.Json;
import io.github.mcengine.mclibs.common.json.JsonNode;
import io.github.mcseere.mcpackage.api.ProviderException;
import io.github.mcseere.mcpackage.api.ProviderException.Reason;
import io.github.mcseere.mcpackage.common.http.HttpErrors;

import java.net.URI;
import java.util.concurrent.CompletableFuture;

/**
 * One provider's requests, with failures that name the platform and what was
 * being fetched.
 *
 * <p>Every future it returns fails only with a {@link ProviderException}
 * (possibly wrapped in a {@link java.util.concurrent.CompletionException}),
 * never a raw I/O error.</p>
 */
final class ProviderRequests {

    /**
     * The platform's display name, for messages.
     */
    private final String name;

    /**
     * Sends the requests.
     */
    private final RestClient rest;

    /**
     * Builds the request side of one provider.
     *
     * @param name The platform's display name, for messages.
     * @param rest Sends the requests.
     */
    ProviderRequests(String name, RestClient rest) {
        this.name = name;
        this.rest = rest;
    }

    /**
     * Builds a URI under the base URL.
     *
     * @param pathAndQuery The path, starting with {@code /} or {@code ?}, already encoded.
     * @return The URI.
     */
    URI api(String pathAndQuery) {
        return this.rest.uri(pathAndQuery);
    }

    /**
     * Fetches an address. One outside the base URL gets no token and must be https.
     *
     * @param uri    The address.
     * @param accept The {@code Accept} header; null for none.
     * @param what   What is being fetched, for messages.
     * @return A future completing with the successful response.
     */
    CompletableFuture<HttpResult> get(URI uri, String accept, String what) {
        if (!"https".equalsIgnoreCase(uri.getScheme()) && !this.rest.isApi(uri)) {
            return ProviderCalls.failed(Reason.UNSUPPORTED, this.name + " offers " + what
                    + " only at an address that is not https, so it is not downloaded.");
        }
        return HttpErrors.explained(this.name, what, () -> this.rest.get(uri, accept));
    }

    /**
     * Fetches and parses a JSON document under the base URL.
     *
     * @param pathAndQuery The path and query.
     * @param what         What is being fetched, for messages.
     * @return A future completing with the parsed document.
     */
    CompletableFuture<JsonNode> getJson(String pathAndQuery, String what) {
        return HttpErrors.explained(this.name, what, () -> this.rest.getJson(pathAndQuery));
    }

    /**
     * Posts an empty body and parses the JSON answer.
     *
     * @param pathAndQuery The path and query.
     * @param what         What is being fetched, for messages.
     * @return A future completing with the parsed document.
     */
    CompletableFuture<JsonNode> postForJson(String pathAndQuery, String what) {
        return HttpErrors.explained(this.name, what,
                () -> this.rest.post(pathAndQuery, "application/json").thenApply(result -> Json.parse(result.text())));
    }
}
