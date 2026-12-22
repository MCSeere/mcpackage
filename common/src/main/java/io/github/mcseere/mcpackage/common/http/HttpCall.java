package io.github.mcseere.mcpackage.common.http;

import java.net.URI;
import java.util.Map;

/**
 * One HTTP request a provider makes.
 *
 * @param method  {@code GET} or {@code POST}.
 * @param uri     The full request URI.
 * @param headers The request headers.
 * @param body    The request body; empty for none.
 */
public record HttpCall(String method, URI uri, Map<String, String> headers, String body) {

    /**
     * Normalizes the fields and copies the headers.
     */
    public HttpCall {
        method = (method == null || method.isBlank()) ? "GET" : method;
        headers = (headers == null) ? Map.of() : Map.copyOf(headers);
        body = (body == null) ? "" : body;
    }

    /**
     * Builds a {@code GET} request.
     *
     * @param uri     The URI.
     * @param headers The headers.
     * @return The request.
     */
    public static HttpCall get(URI uri, Map<String, String> headers) {
        return new HttpCall("GET", uri, headers, "");
    }

    /**
     * Builds a {@code POST} request with an empty body.
     *
     * @param uri     The URI.
     * @param headers The headers.
     * @return The request.
     */
    public static HttpCall post(URI uri, Map<String, String> headers) {
        return new HttpCall("POST", uri, headers, "");
    }
}
