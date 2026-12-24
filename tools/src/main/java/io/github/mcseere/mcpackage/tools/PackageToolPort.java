package io.github.mcseere.mcpackage.tools;

import io.github.mcengine.mclibs.api.agent.ToolCaller;

import java.util.concurrent.CompletableFuture;

/**
 * What the tools need from the running server, in plain data.
 *
 * <p>The Bukkit side implements this; the tools never see a platform or an
 * MCAgents type. An implementation must not touch a player entity off its
 * owning thread.</p>
 */
public interface PackageToolPort {

    /**
     * Decides whether a caller may use a tool guarded by a node.
     *
     * @param caller     Who the call runs for.
     * @param permission The node the tool requires.
     * @return A future completing with true when the caller is the server, or an
     *         online player holding the node.
     */
    CompletableFuture<Boolean> isAllowed(ToolCaller caller, String permission);

    /**
     * Reports whether a plugin of a given name is installed on this server.
     *
     * @param pluginName The plugin name, compared ignoring case.
     * @return True when it is.
     */
    boolean isPluginInstalled(String pluginName);
}
