package io.github.mcseere.mcpackage.tools;

import io.github.mcseere.mcpackage.common.Failures;

import java.lang.reflect.InvocationHandler;
import java.lang.reflect.Method;
import java.util.Map;
import java.util.concurrent.CompletableFuture;

/**
 * Forwards each call made on an {@code AITool} proxy to the {@link PluginTool}
 * it presents, matching methods by name and arity.
 */
final class ToolInvocationHandler implements InvocationHandler {

    /**
     * The tool being presented.
     */
    private final PluginTool tool;

    /**
     * Builds the handler.
     *
     * @param tool The tool being presented.
     */
    ToolInvocationHandler(PluginTool tool) {
        this.tool = tool;
    }

    @Override
    public Object invoke(Object proxy, Method method, Object[] args) throws Throwable {
        return invoke(this.tool, proxy, method, args);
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
            case "getPermission":
                if (arity == 0) {
                    return tool.getPermission();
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
            CompletableFuture<String> result = tool.execute(args, AccountReader.toCaller(account));
            return (result == null) ? CompletableFuture.completedFuture("Error: The tool returned no result.") : result;
        } catch (RuntimeException e) {
            return CompletableFuture.completedFuture("Error: " + Failures.message(e));
        }
    }
}
