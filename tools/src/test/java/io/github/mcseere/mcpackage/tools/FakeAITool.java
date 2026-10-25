package io.github.mcseere.mcpackage.tools;

import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;

/**
 * A stand-in for MCAgents' {@code AITool}, with the same method shapes, so the
 * adapter can be tested without MCAgents on the classpath.
 */
public interface FakeAITool {

    /** @return The tool name. */
    String getName();

    /** @return The tool description. */
    String getDescription();

    /** @return The parameter schema. */
    String getParametersJsonSchema();

    /** @return The category ids. */
    List<String> getCategories();

    /**
     * @param arguments The call's arguments.
     * @param account   The calling account.
     * @return The answer.
     */
    CompletableFuture<String> execute(Map<String, Object> arguments, FakeAccount account);

    /**
     * A stand-in for MCAgents' {@code AIAccount} record.
     *
     * @param accountType The caller type.
     * @param accountUuid The caller id.
     * @param token       A secret the adapter must not need.
     */
    record FakeAccount(String accountType, String accountUuid, String token) {
    }
}
