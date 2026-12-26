package io.github.mcseere.mcpackage.common.provider;

import io.github.mcseere.mcpackage.api.model.PlatformType;

/**
 * Finds the token to send to a platform. A token is only ever sent to its own platform.
 */
@FunctionalInterface
public interface PlatformTokenSource {

    /** Finds none, so only public projects are read. */
    PlatformTokenSource NONE = (platform, projectId) -> "";

    /**
     * Finds the token for a project. It may read a database, so it is called off the game threads.
     *
     * @param platform  The platform.
     * @param projectId The project; empty for a request that is about none, such as a search.
     * @return The token, empty when there is none.
     */
    String find(PlatformType platform, String projectId);
}
