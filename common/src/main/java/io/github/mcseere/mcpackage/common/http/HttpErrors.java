package io.github.mcseere.mcpackage.common.http;

import io.github.mcengine.mclibs.common.http.HttpResult;
import io.github.mcengine.mclibs.common.http.HttpStatusException;
import io.github.mcseere.mcpackage.api.ProviderException;
import io.github.mcseere.mcpackage.api.ProviderException.Reason;

import java.net.http.HttpTimeoutException;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionException;
import java.util.function.Supplier;

/**
 * Turns HTTP failures into {@link ProviderException}s with readable messages.
 */
public final class HttpErrors {

    /**
     * Prevents instantiation: this class is a holder of static helpers.
     */
    private HttpErrors() {
    }

    /**
     * Runs a request so that it fails only with a {@link ProviderException},
     * possibly wrapped in a {@link CompletionException}.
     *
     * @param platform The platform's display name, for the message.
     * @param what     What is being fetched, for the message.
     * @param request  The request.
     * @param <T>      The result type.
     * @return The request's future, with readable failures.
     */
    public static <T> CompletableFuture<T> explained(String platform, String what, Supplier<CompletableFuture<T>> request) {
        CompletableFuture<T> sent;
        try {
            sent = request.get();
        } catch (RuntimeException e) {
            sent = CompletableFuture.failedFuture(e);
        }
        return sent.exceptionally(failure -> {
            throw wrap(platform, what, failure);
        });
    }

    /**
     * Converts an unsuccessful response into the matching provider error.
     *
     * <p>A 403 counts as a rate limit only when the platform says the limit is
     * spent (GitHub's {@code x-ratelimit-remaining: 0}); otherwise it is an
     * authorization failure.</p>
     *
     * @param platform The platform's display name, for the message.
     * @param what     What was being fetched, for the message.
     * @param result   The response.
     * @return The error.
     */
    private static ProviderException forStatus(String platform, String what, HttpResult result) {
        int status = result.status();
        boolean limitSpent = "0".equals(result.header("x-ratelimit-remaining").orElse(""));
        if (status == 429 || (status == 403 && limitSpent)) {
            String retry = result.header("retry-after").map(s -> " Try again in " + s + "s.").orElse(" Try again later.");
            return new ProviderException(Reason.RATE_LIMITED, platform + " rate limit reached while fetching " + what + "." + retry);
        }
        if (status == 401 || status == 403) {
            return new ProviderException(Reason.UNAUTHORIZED, platform + " refused access to " + what
                    + " (HTTP " + status + "). Set a token that may read it with /mclibs token set.");
        }
        if (status == 404) {
            return new ProviderException(Reason.NOT_FOUND, platform + " has no " + what + ".");
        }
        return new ProviderException(Reason.NETWORK, platform + " answered HTTP " + status + " for " + what + ".");
    }

    /**
     * Converts any failure into a provider error, keeping one already converted.
     *
     * @param platform The platform's display name, for the message.
     * @param what     What was being fetched, for the message.
     * @param failure  The failure, possibly wrapped by a future.
     * @return The error.
     */
    public static ProviderException wrap(String platform, String what, Throwable failure) {
        Throwable cause = unwrap(failure);
        if (cause instanceof ProviderException provider) {
            return provider;
        }
        if (cause instanceof HttpStatusException refused) {
            return forStatus(platform, what, refused.result());
        }
        if (cause instanceof HttpTimeoutException) {
            return new ProviderException(Reason.NETWORK, platform + " timed out while fetching " + what + ".", cause);
        }
        if (cause instanceof IllegalArgumentException) {
            return new ProviderException(Reason.INVALID_RESPONSE, platform + " sent an unreadable answer for "
                    + what + ": " + cause.getMessage(), cause);
        }
        String detail = (cause.getMessage() == null) ? cause.getClass().getSimpleName() : cause.getMessage();
        return new ProviderException(Reason.NETWORK, "Could not reach " + platform + " for " + what + ": " + detail, cause);
    }

    /**
     * Strips the {@link CompletionException} layers a future adds.
     *
     * @param failure The failure.
     * @return The failure that actually happened.
     */
    public static Throwable unwrap(Throwable failure) {
        Throwable cause = failure;
        while ((cause instanceof CompletionException || cause instanceof java.util.concurrent.ExecutionException)
                && cause.getCause() != null) {
            cause = cause.getCause();
        }
        return cause;
    }
}
