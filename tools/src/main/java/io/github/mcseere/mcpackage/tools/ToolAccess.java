package io.github.mcseere.mcpackage.tools;

import io.github.mcengine.mclibs.api.agent.ToolCaller;
import io.github.mcseere.mcpackage.common.Failures;

import java.util.concurrent.CompletableFuture;
import java.util.function.Supplier;

/**
 * The fail closed permission check every tool runs first, and the guard that
 * turns any failure into an answer.
 */
final class ToolAccess {

    /**
     * Prevents instantiation: this class is a holder of a static check.
     */
    private ToolAccess() {
    }

    /**
     * Runs a tool body for a caller holding a node, or refuses the caller.
     *
     * <p>A null caller, an unknown caller type, an offline player, or a player
     * without the node is refused. A body that throws, or whose future fails, is
     * answered with {@code Error:} and the failure's message.</p>
     *
     * @param port       The server side, which decides the permission.
     * @param caller     Who the call runs for.
     * @param permission The node the tool requires.
     * @param body       The tool body.
     * @return A future completing with the body's answer, the refusal, or the error.
     */
    static CompletableFuture<String> run(PackageToolPort port, ToolCaller caller, String permission,
                                         Supplier<CompletableFuture<String>> body) {
        if (caller == null || !(caller.isServer() || caller.playerUuid().isPresent())) {
            return CompletableFuture.completedFuture(denied(permission));
        }
        CompletableFuture<Boolean> allowed;
        try {
            allowed = port.isAllowed(caller, permission);
        } catch (RuntimeException e) {
            allowed = CompletableFuture.failedFuture(e);
        }
        // A body may read the records from the central server, so it never runs on the player's thread.
        return allowed.thenComposeAsync(ok -> {
            if (!Boolean.TRUE.equals(ok)) {
                return CompletableFuture.completedFuture(denied(permission));
            }
            try {
                CompletableFuture<String> answer = body.get();
                return (answer == null) ? CompletableFuture.completedFuture("Error: The tool returned no result.") : answer;
            } catch (RuntimeException e) {
                return CompletableFuture.<String>failedFuture(e);
            }
        }).exceptionally(e -> "Error: " + Failures.message(e));
    }

    /**
     * Builds the refusal for a node.
     *
     * @param permission The node.
     * @return The refusal text.
     */
    static String denied(String permission) {
        return "Error: This tool needs the " + permission + " permission, held by the server console or an online "
                + "player granted it.";
    }
}
