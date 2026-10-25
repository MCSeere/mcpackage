package io.github.mcseere.mcpackage.api;

/**
 * A provider call that failed, with a message fit to show as it is.
 *
 * <p>The {@link Reason} lets a caller react to a class of failure, such as
 * backing off after {@link Reason#RATE_LIMITED}, without parsing the message.</p>
 */
public class ProviderException extends RuntimeException {

    /**
     * Why a provider call failed.
     */
    public enum Reason {
        /** The project, version or file does not exist. */
        NOT_FOUND,
        /** The platform refused the call because too many were made. */
        RATE_LIMITED,
        /** The platform needs a token, or refused the one configured. */
        UNAUTHORIZED,
        /** The platform could not be reached, or timed out. */
        NETWORK,
        /** The platform answered with something that could not be read. */
        INVALID_RESPONSE,
        /** The platform does not offer the operation, or not for this input. */
        UNSUPPORTED,
        /** The input was not a valid project, version or query. */
        INVALID_INPUT,
        /** The jar could not be written to disk. */
        STORAGE
    }

    /**
     * Serialization id, kept stable across builds.
     */
    private static final long serialVersionUID = 1L;

    /**
     * Why the call failed.
     */
    private final Reason reason;

    /**
     * Builds the exception.
     *
     * @param reason  Why the call failed.
     * @param message A message fit to show as it is.
     */
    public ProviderException(Reason reason, String message) {
        super(message);
        this.reason = reason;
    }

    /**
     * Builds the exception around the failure that caused it.
     *
     * @param reason  Why the call failed.
     * @param message A message fit to show as it is.
     * @param cause   The underlying failure.
     */
    public ProviderException(Reason reason, String message, Throwable cause) {
        super(message, cause);
        this.reason = reason;
    }

    /**
     * Gets why the call failed.
     *
     * @return The reason.
     */
    public Reason reason() {
        return this.reason;
    }
}
