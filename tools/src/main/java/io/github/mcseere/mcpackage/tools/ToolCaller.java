package io.github.mcseere.mcpackage.tools;

import java.util.Optional;
import java.util.UUID;

/**
 * Who a tool call runs for, read off MCAgents' {@code AIAccount}.
 *
 * <p>Only the two fields a tool needs to identify its caller are carried; the
 * account's token never leaves MCAgents.</p>
 *
 * @param accountType The caller type, for example {@code player} or {@code server}.
 * @param accountUuid The caller's identifier within that type.
 */
public record ToolCaller(String accountType, String accountUuid) {

    /**
     * The caller type MCAgents gives a player.
     */
    public static final String PLAYER_TYPE = "player";

    /**
     * The caller type MCAgents gives the server itself: the console, an
     * operator command, or a background job acting for the server.
     */
    public static final String SERVER_TYPE = "server";

    /**
     * Reports whether the caller is a player account.
     *
     * @return True when the caller type is {@code player}.
     */
    public boolean isPlayer() {
        return PLAYER_TYPE.equalsIgnoreCase(this.accountType);
    }

    /**
     * Reports whether the caller is the server itself.
     *
     * @return True when the caller type is {@code server}.
     */
    public boolean isServer() {
        return SERVER_TYPE.equalsIgnoreCase(this.accountType);
    }

    /**
     * Parses the caller's identifier as a player UUID.
     *
     * @return The UUID, or empty when the caller is not a player or the
     *         identifier is not a UUID.
     */
    public Optional<UUID> playerUuid() {
        if (!isPlayer() || this.accountUuid == null) {
            return Optional.empty();
        }
        try {
            return Optional.of(UUID.fromString(this.accountUuid));
        } catch (IllegalArgumentException e) {
            return Optional.empty();
        }
    }
}
