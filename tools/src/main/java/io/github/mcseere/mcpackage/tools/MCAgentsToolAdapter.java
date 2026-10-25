package io.github.mcseere.mcpackage.tools;

import io.github.mcseere.mcpackage.common.Failures;

import java.lang.reflect.InvocationHandler;
import java.lang.reflect.Method;
import java.lang.reflect.Proxy;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Presents a {@link PluginTool} to MCAgents as one of its own {@code AITool}s.
 *
 * <p>MCPackage is never compiled against MCAgents, so the {@code AITool}
 * interface is loaded by name from the MCAgents plugin's class loader and
 * implemented with a {@link Proxy}. Every call is forwarded to the plugin tool;
 * the {@code AIAccount} record MCAgents passes to {@code execute} is read
 * reflectively and turned into a {@link ToolCaller}, so no MCAgents type reaches
 * the tool.</p>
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
     * Account accessors resolved per record class, so each is looked up once.
     */
    private static final Map<Class<?>, Map<String, Method>> ACCESSORS = new ConcurrentHashMap<>();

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
        InvocationHandler handler = (proxy, method, args) -> invoke(tool, proxy, method, args);
        return Proxy.newProxyInstance(toolInterface.getClassLoader(), new Class<?>[]{toolInterface}, handler);
    }

    /**
     * Forwards one proxied call to the plugin tool.
     *
     * @param tool   The tool being presented.
     * @param proxy  The proxy the call was made on.
     * @param method The interface method called.
     * @param args   The call's arguments; null when there are none.
     * @return The tool's answer.
     * @throws Throwable When a default method the tool does not mirror fails.
     */
    private static Object invoke(PluginTool tool, Object proxy, Method method, Object[] args) throws Throwable {
        int arity = (args == null) ? 0 : args.length;
        switch (method.getName()) {
            case "getName":
                if (arity == 0) {
                    return tool.getName();
                }
                break;
            case "getDescription":
                if (arity == 0) {
                    return tool.getDescription();
                }
                break;
            case "getParametersJsonSchema":
                if (arity == 0) {
                    return tool.getParametersJsonSchema();
                }
                break;
            case "getCategories":
                if (arity == 0) {
                    return tool.getCategories();
                }
                break;
            case "execute":
                if (arity == 2) {
                    return execute(tool, args[0], args[1]);
                }
                break;
            case "equals":
                if (arity == 1) {
                    return proxy == args[0];
                }
                break;
            case "hashCode":
                if (arity == 0) {
                    return System.identityHashCode(proxy);
                }
                break;
            case "toString":
                if (arity == 0) {
                    return "MCPackage tool '" + tool.getName() + "'";
                }
                break;
            default:
                break;
        }
        // A method a later MCAgents adds with a default body keeps that body.
        if (method.isDefault()) {
            return InvocationHandler.invokeDefault(proxy, method, args);
        }
        throw new UnsupportedOperationException("MCPackage tool '" + tool.getName()
                + "' does not implement " + method.getName() + ".");
    }

    /**
     * Runs the tool, converting MCAgents' account record into a caller and
     * turning any failure into an answer the AI can read.
     *
     * @param tool      The tool being presented.
     * @param arguments The arguments map MCAgents passed.
     * @param account   The {@code AIAccount} record MCAgents passed.
     * @return A future completing with the tool's answer.
     */
    @SuppressWarnings("unchecked")
    private static CompletableFuture<String> execute(PluginTool tool, Object arguments, Object account) {
        try {
            Map<String, Object> args = (arguments instanceof Map<?, ?> map) ? (Map<String, Object>) map : Map.of();
            CompletableFuture<String> result = tool.execute(args, toCaller(account));
            return (result == null) ? CompletableFuture.completedFuture("Error: The tool returned no result.") : result;
        } catch (RuntimeException e) {
            return CompletableFuture.completedFuture("Error: " + Failures.message(e));
        }
    }

    /**
     * Reads the caller off MCAgents' {@code AIAccount} record.
     *
     * @param account The account record; may be null.
     * @return The caller, with null fields when the record could not be read.
     */
    static ToolCaller toCaller(Object account) {
        if (account == null) {
            return new ToolCaller(null, null);
        }
        return new ToolCaller(readString(account, "accountType"), readString(account, "accountUuid"));
    }

    /**
     * Reads a no-argument accessor as text, caching the lookup per class.
     *
     * @param target The object to read from.
     * @param name   The accessor name.
     * @return The value as a string, or null when it is absent or failed.
     */
    private static String readString(Object target, String name) {
        Method accessor = ACCESSORS
                .computeIfAbsent(target.getClass(), type -> new ConcurrentHashMap<>())
                .computeIfAbsent(name, key -> findAccessor(target.getClass(), key));
        if (accessor == null) {
            return null;
        }
        try {
            Object value = accessor.invoke(target);
            return (value == null) ? null : value.toString();
        } catch (ReflectiveOperationException | RuntimeException e) {
            return null;
        }
    }

    /**
     * Looks a public no-argument method up, returning null instead of throwing.
     *
     * @param type The class to search.
     * @param name The method name.
     * @return The method, or null when the class does not declare it.
     */
    private static Method findAccessor(Class<?> type, String name) {
        try {
            return type.getMethod(name);
        } catch (NoSuchMethodException e) {
            return null;
        }
    }
}
