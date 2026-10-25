package io.github.mcseere.mcpackage.bukkit.bridge.mcagents;

import io.github.mcseere.mcpackage.tools.PackageTools;
import io.github.mcseere.mcpackage.tools.MCAgentsToolAdapter;
import io.github.mcseere.mcpackage.tools.PluginTool;
import org.bukkit.plugin.Plugin;

import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.List;
import java.util.logging.Logger;

/**
 * Registers MCPackage's AI tools with MCAgents, by reflection.
 *
 * <p>Reuses the binding {@link MCAgentsBridge} already made at enable — the
 * same plugin and provider — instead of looking MCAgents up a second time. The
 * {@code AITool} interface is loaded from the MCAgents plugin's class loader,
 * each tool is wrapped in a proxy implementing it, and every proxy is handed to:</p>
 *
 * <pre>
 * void MCAgentsProvider#registerTool(AITool)
 * boolean MCAgentsProvider#registerCategory(String, String)   (optional)
 * </pre>
 *
 * <p><strong>The tools are optional.</strong> Without MCAgents, or with a build
 * of it whose tool contract cannot be bound, the tools are off: one message is
 * logged and the package commands keep running.</p>
 */
public final class MCAgentsToolRegistrar {

    /**
     * Prevents instantiation: this class is a holder of a static registration.
     */
    private MCAgentsToolRegistrar() {
    }

    /**
     * Registers every tool with the MCAgents the bridge is bound to.
     *
     * @param bridge The bound bridge; registration is skipped when it is unavailable.
     * @param tools  The tools to register.
     * @param logger The plugin logger.
     * @return The names of the tools handed to MCAgents; empty when none were.
     */
    public static List<String> register(MCAgentsBridge bridge, List<PluginTool> tools, Logger logger) {
        Plugin mcagents = (bridge == null) ? null : bridge.plugin();
        Object provider = (bridge == null) ? null : bridge.provider();
        if (bridge == null || !bridge.isAvailable()) {
            logger.info(MCAgentsBridge.PLUGIN_NAME + " is not available; MCPackage registers no AI tools.");
            return List.of();
        }

        try {
            ClassLoader loader = mcagents.getClass().getClassLoader();
            Class<?> toolInterface = Class.forName(MCAgentsToolAdapter.AI_TOOL_CLASS, false, loader);
            Method registerTool = provider.getClass().getMethod("registerTool", toolInterface);

            // Optional: an older MCAgents without it still runs the tools under
            // whatever categories it already knows.
            Method registerCategory = findMethod(provider.getClass(), "registerCategory", String.class, String.class);
            if (registerCategory != null) {
                registerCategory.invoke(provider, PackageTools.CATEGORY_ID, PackageTools.CATEGORY_DESCRIPTION);
            }

            List<String> names = new ArrayList<>(tools.size());
            for (PluginTool tool : tools) {
                registerTool.invoke(provider, MCAgentsToolAdapter.create(toolInterface, tool));
                names.add(tool.getName());
            }
            logger.info("Registered " + names.size() + " AI tool(s) with " + MCAgentsBridge.PLUGIN_NAME + ": "
                    + String.join(", ", names) + ".");
            return List.copyOf(names);
        } catch (ReflectiveOperationException | RuntimeException | LinkageError e) {
            Throwable cause = (e.getCause() == null) ? e : e.getCause();
            logger.warning("Could not register MCPackage's AI tools with " + MCAgentsBridge.PLUGIN_NAME + ": "
                    + cause + ". The package commands keep working without them.");
            return List.of();
        }
    }

    /**
     * Looks a public method up, returning null instead of throwing.
     *
     * @param type       The class to search.
     * @param name       The method name.
     * @param parameters The parameter types.
     * @return The method, or null when the class does not declare it.
     */
    private static Method findMethod(Class<?> type, String name, Class<?>... parameters) {
        try {
            return type.getMethod(name, parameters);
        } catch (NoSuchMethodException e) {
            return null;
        }
    }
}
