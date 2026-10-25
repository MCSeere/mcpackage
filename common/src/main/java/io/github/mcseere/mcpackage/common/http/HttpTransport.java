package io.github.mcseere.mcpackage.common.http;

import java.util.concurrent.CompletableFuture;

/**
 * Sends one HTTP request without blocking.
 *
 * <p>The providers talk to this seam rather than to {@code java.net.http}
 * directly, so they can be tested against recorded answers.</p>
 */
@FunctionalInterface
public interface HttpTransport {

    /**
     * Sends a request and reads the whole response.
     *
     * <p>A non-2xx status is a normal result, not a failure; the future fails
     * only when no response arrived at all.</p>
     *
     * @param call The request.
     * @return A future completing with the response.
     */
    CompletableFuture<HttpResult> send(HttpCall call);
}
