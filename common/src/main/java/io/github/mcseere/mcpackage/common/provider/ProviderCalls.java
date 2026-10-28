package io.github.mcseere.mcpackage.common.provider;

import io.github.mcseere.mcpackage.api.ProviderException;
import io.github.mcseere.mcpackage.api.ProviderException.Reason;

import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.CompletableFuture;
import java.util.function.Supplier;

/**
 * The argument checks and future helpers every provider shares.
 */
final class ProviderCalls {

    /**
     * Prevents instantiation: this class is a holder of static helpers.
     */
    private ProviderCalls() {
    }

    /**
     * Tries a list of lookups in order and keeps the first that finds something.
     *
     * @param lookups The lookups, cheapest or most accurate first.
     * @param <T>     The result type.
     * @return A future completing with the first present result, or empty.
     */
    static <T> CompletableFuture<Optional<T>> firstPresent(List<Supplier<CompletableFuture<Optional<T>>>> lookups) {
        CompletableFuture<Optional<T>> chain = CompletableFuture.completedFuture(Optional.empty());
        for (Supplier<CompletableFuture<Optional<T>>> lookup : lookups) {
            chain = chain.thenCompose(found -> found.isPresent() ? CompletableFuture.completedFuture(found) : lookup.get());
        }
        return chain;
    }

    /**
     * Builds a future already failed with a provider error.
     *
     * @param reason  Why.
     * @param message The message.
     * @param <T>     The future's type.
     * @return The failed future.
     */
    static <T> CompletableFuture<T> failed(Reason reason, String message) {
        return CompletableFuture.failedFuture(new ProviderException(reason, message));
    }

    /**
     * URL-encodes one query value or path segment.
     *
     * @param value The raw value.
     * @return The encoded value, with spaces as {@code %20}.
     */
    static String encode(String value) {
        return URLEncoder.encode(value, StandardCharsets.UTF_8).replace("+", "%20");
    }

    /**
     * Clamps a requested result count to what a platform accepts.
     *
     * @param limit The requested count.
     * @param max   The platform's maximum.
     * @return A count between 1 and the maximum.
     */
    static int clamp(int limit, int max) {
        return Math.max(1, Math.min(limit, max));
    }

    /**
     * Rejects a blank argument.
     *
     * @param value The value.
     * @param what  What it is, for the message.
     * @return The stripped value.
     * @throws ProviderException When it is blank.
     */
    static String require(String value, String what) {
        if (value == null || value.isBlank()) {
            throw new ProviderException(Reason.INVALID_INPUT, what + " must not be empty.");
        }
        return value.strip();
    }

    /**
     * Runs a call whose argument checks may throw, turning that into a failed future.
     *
     * @param body The call.
     * @param <T>  The future's type.
     * @return The call's future, or a failed one.
     */
    static <T> CompletableFuture<T> guarded(Supplier<CompletableFuture<T>> body) {
        try {
            return body.get();
        } catch (ProviderException e) {
            return CompletableFuture.failedFuture(e);
        }
    }
}
