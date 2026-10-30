package io.github.mcseere.mcpackage.tools;

import java.lang.reflect.Proxy;

/**
 * Presents a {@link PluginTool} to MCAgents as one of its own {@code AITool}s.
 *
 * <p>MCPackage is never compiled against MCAgents, so the {@code AITool}
 * interface is loaded by name from the MCAgents plugin's class loader and
 * implemented with a {@link Proxy}. {@link ToolInvocationHandler} forwards
 * every call to the plugin tool, and {@link AccountReader} turns the
 * {@code AIAccount} record MCAgents passes to {@code execute} into a
 * {@link ToolCaller}, so no MCAgents type reaches the tool.</p>
 *
 * <p>The contract mirrored here is, as of MCAgents 1.0:</p>
 * <pre>
 * String getName()
 * String getDescription()
 * String getParametersJsonSchema()
 * List&lt;String&gt; getCategories()
 * CompletableFuture&lt;String&gt; execute(Map&lt;String, Object&gt;, AIAccount)
 * </pre>
 */
public final class MCAgentsToolAdapter {

    /**
     * The fully qualified name of MCAgents' tool interface. Written as a string
     * on purpose: this module never imports an MCAgents type.
     */
    public static final String AI_TOOL_CLASS = "io.github.mcpaimon.mcagents.tools.AITool";

    /**
     * Prevents instantiation: this class is a holder of static factories.
     */
    private MCAgentsToolAdapter() {
    }

    /**
     * Loads MCAgents' tool interface from its plugin's class loader.
     *
     * @param loader The MCAgents plugin's class loader.
     * @return The {@code AITool} interface.
     * @throws ClassNotFoundException When that loader has no such interface.
     */
    public static Class<?> loadToolInterface(ClassLoader loader) throws ClassNotFoundException {
        Class<?> type = Class.forName(AI_TOOL_CLASS, false, loader);
        if (!type.isInterface()) {
            throw new ClassNotFoundException(AI_TOOL_CLASS + " is not an interface in this MCAgents build.");
        }
        return type;
    }

    /**
     * Builds the proxy for one tool, loading the interface from a class loader.
     *
     * @param loader The MCAgents plugin's class loader.
     * @param tool   The tool to present.
     * @return An object implementing MCAgents' {@code AITool}.
     * @throws ClassNotFoundException When that loader has no {@code AITool}.
     */
    public static Object create(ClassLoader loader, PluginTool tool) throws ClassNotFoundException {
        return create(loadToolInterface(loader), tool);
    }

    /**
     * Builds the proxy for one tool against an already loaded interface.
     *
     * @param toolInterface MCAgents' {@code AITool} interface.
     * @param tool          The tool to present.
     * @return An object implementing that interface.
     */
    public static Object create(Class<?> toolInterface, PluginTool tool) {
        if (tool == null) {
            throw new IllegalArgumentException("tool must not be null");
        }
        return Proxy.newProxyInstance(toolInterface.getClassLoader(), new Class<?>[]{toolInterface},
                new ToolInvocationHandler(tool));
    }
}
