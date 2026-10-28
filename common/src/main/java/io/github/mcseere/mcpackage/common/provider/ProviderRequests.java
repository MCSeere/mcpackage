package io.github.mcseere.mcpackage.common.provider;

import io.github.mcseere.mcpackage.api.ProviderException;
import io.github.mcseere.mcpackage.api.ProviderException.Reason;
import io.github.mcseere.mcpackage.common.http.HttpCall;
import io.github.mcseere.mcpackage.common.http.HttpErrors;
import io.github.mcseere.mcpackage.common.http.HttpResult;
import io.github.mcseere.mcpackage.common.http.HttpTransport;
import io.github.mcseere.mcpackage.common.json.Json;
import io.github.mcseere.mcpackage.common.json.JsonNode;

import java.net.URI;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.CompletableFuture;
import java.util.function.Consumer;

/**
 * One provider's HTTP side: the base URL, the request headers, status handling
 * and JSON reading.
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
    private final HttpTransport transport;

    /**
     * The base URL every API path is under.
     */
    private final String baseUrl;

    /**
     * The {@code User-Agent} sent with every request.
     */
    private final String userAgent;

    /**
     * Adds the platform's authentication headers.
     */
    private final Consumer<Map<String, String>> authenticator;

    /**
     * Builds the request side of one provider.
     *
     * @param name          The platform's display name, for messages.
     * @param transport     Sends the requests.
     * @param baseUrl       The base URL every API path is under.
     * @param userAgent     The {@code User-Agent} sent with every request.
     * @param authenticator Adds the platform's authentication headers.
     */
    ProviderRequests(String name, HttpTransport transport, String baseUrl, String userAgent,
                     Consumer<Map<String, String>> authenticator) {
        this.name = name;
        this.transport = transport;
        this.baseUrl = baseUrl;
        this.userAgent = userAgent;
        this.authenticator = authenticator;
    }

    /**
     * Builds a URI under the base URL.
     *
     * @param pathAndQuery The path, starting with {@code /} or {@code ?}, already encoded.
     * @return The URI.
     */
    URI api(String pathAndQuery) {
        return URI.create(this.baseUrl + pathAndQuery);
    }

    /**
     * Builds the headers every request carries.
     *
     * @param accept The {@code Accept} header; null for none.
     * @return The headers, authentication included.
     */
    Map<String, String> headers(String accept) {
        Map<String, String> headers = new LinkedHashMap<>();
        headers.put("User-Agent", this.userAgent);
        if (accept != null) {
            headers.put("Accept", accept);
        }
        this.authenticator.accept(headers);
        return headers;
    }

    /**
     * Sends a request, failing the future on a non-2xx status.
     *
     * @param call The request.
     * @param what What is being fetched, for messages.
     * @return A future completing with the successful response.
     */
    CompletableFuture<HttpResult> fetch(HttpCall call, String what) {
        CompletableFuture<HttpResult> sent;
        try {
            sent = this.transport.send(call);
        } catch (RuntimeException e) {
            sent = CompletableFuture.failedFuture(e);
        }
        return sent.handle((result, failure) -> {
            if (failure != null) {
                throw HttpErrors.wrap(this.name, what, failure);
            }
            if (!result.isSuccess()) {
                throw HttpErrors.forStatus(this.name, what, result);
            }
            return result;
        });
    }

    /**
     * Fetches and parses a JSON document under the base URL.
     *
     * @param pathAndQuery The path and query.
     * @param what         What is being fetched, for messages.
     * @return A future completing with the parsed document.
     */
    CompletableFuture<JsonNode> getJson(String pathAndQuery, String what) {
        return fetch(HttpCall.get(api(pathAndQuery), headers("application/json")), what)
                .thenApply(result -> parseJson(result, what));
    }

    /**
     * Fetches text that may legitimately be absent.
     *
     * @param call The request.
     * @param what What is being fetched, for messages.
     * @return A future completing with the text, or empty on a 404.
     */
    CompletableFuture<Optional<String>> getOptionalText(HttpCall call, String what) {
        return fetch(call, what).thenApply(result -> Optional.of(result.text()))
                .exceptionally(failure -> {
                    ProviderException error = HttpErrors.wrap(this.name, what, failure);
                    if (error.reason() == Reason.NOT_FOUND) {
                        return Optional.empty();
                    }
                    throw error;
                });
    }

    /**
     * Parses a JSON body, reporting an unreadable one as a provider error.
     *
     * @param result The response.
     * @param what   What was fetched, for messages.
     * @return The parsed document.
     */
    JsonNode parseJson(HttpResult result, String what) {
        try {
            return Json.parse(result.text());
        } catch (IllegalArgumentException e) {
            throw new ProviderException(Reason.INVALID_RESPONSE, this.name + " sent unreadable JSON for " + what + ".", e);
        }
    }
}
