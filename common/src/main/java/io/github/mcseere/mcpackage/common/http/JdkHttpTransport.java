package io.github.mcseere.mcpackage.common.http;

import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.CompletableFuture;

/**
 * The {@link HttpTransport} backed by the JDK's own HTTP client.
 *
 * <p>Requests run on the client's own executor, never on the caller's thread,
 * and follow redirects except from HTTPS to HTTP. Every request carries the
 * configured timeout.</p>
 */
public final class JdkHttpTransport implements HttpTransport {

    /**
     * The shared client.
     */
    private final HttpClient client;

    /**
     * The timeout every request carries.
     */
    private final Duration timeout;

    /**
     * Builds the transport.
     *
     * @param timeout How long one request may take, connection included.
     */
    public JdkHttpTransport(Duration timeout) {
        this.timeout = timeout;
        this.client = HttpClient.newBuilder()
                .connectTimeout(timeout)
                .followRedirects(HttpClient.Redirect.NORMAL)
                .build();
    }

    @Override
    public CompletableFuture<HttpResult> send(HttpCall call) {
        HttpRequest.Builder request = HttpRequest.newBuilder(call.uri()).timeout(this.timeout);
        call.headers().forEach(request::header);
        if ("POST".equalsIgnoreCase(call.method())) {
            request.POST(HttpRequest.BodyPublishers.ofString(call.body()));
        } else {
            request.GET();
        }
        try {
            return this.client.sendAsync(request.build(), HttpResponse.BodyHandlers.ofByteArray())
                    .thenApply(JdkHttpTransport::toResult);
        } catch (IllegalArgumentException e) {
            return CompletableFuture.failedFuture(e);
        }
    }

    /**
     * Converts a JDK response, lowercasing the header names.
     *
     * @param response The response.
     * @return The result.
     */
    private static HttpResult toResult(HttpResponse<byte[]> response) {
        Map<String, List<String>> headers = new LinkedHashMap<>();
        response.headers().map().forEach((name, values) -> headers.put(name.toLowerCase(Locale.ROOT), values));
        return new HttpResult(response.statusCode(), headers, response.body(), response.uri());
    }
}
