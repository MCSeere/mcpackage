package io.github.mcseere.mcpackage.tools;

import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;

/**
 * The local mirror of MCAgents' {@code AITool} contract.
 *
 * <p>MCPackage never compiles against MCAgents, so its tools implement this
 * interface instead and {@link MCAgentsToolAdapter} presents each one to MCAgents
 * as a real {@code AITool}. The methods match that contract one for one, except
 * that {@link #execute(Map, ToolCaller)} receives a {@link ToolCaller} in place
 * of the {@code AIAccount} record.</p>
 */
public interface PluginTool {

    /**
     * Gets the unique snake_case name the AI calls the tool by.
     *
     * @return The tool name.
     */
    String getName();

    /**
     * Gets what the tool does, written for the AI model.
     *
     * @return The tool description.
     */
    String getDescription();

    /**
     * Gets the JSON schema of the arguments the tool takes.
     *
     * @return A valid JSON schema string.
     */
    String getParametersJsonSchema();

    /**
     * Gets the category ids the tool belongs to.
     *
     * @return The category ids.
     */
    List<String> getCategories();

    /**
     * The prefix of the node a tool gets when it does not name one itself.
     */
    String PERMISSION_PREFIX = "mcseere.mcpackage.tool.";

    /**
     * Gets the permission node a player needs before MCAgents offers this tool
     * to the AI or runs it for them; operators always pass and the server
     * caller is never restricted. MCAgents 6.9.0 and later read it through
     * {@link MCAgentsToolAdapter}; older versions ignore it.
     *
     * @return the node; {@value #PERMISSION_PREFIX} followed by the tool name
     *         unless the tool overrides it.
     */
    default String getPermission() {
        return PERMISSION_PREFIX + getName();
    }

    /**
     * Runs the tool.
     *
     * @param arguments The arguments parsed from the AI's function call.
     * @param caller    Who the call runs for.
     * @return A future completing with the text handed back to the AI.
     */
    CompletableFuture<String> execute(Map<String, Object> arguments, ToolCaller caller);
}
