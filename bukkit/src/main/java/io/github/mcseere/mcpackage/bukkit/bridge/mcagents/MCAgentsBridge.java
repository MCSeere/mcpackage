package io.github.mcseere.mcpackage.bukkit.bridge.mcagents;

import org.bukkit.Bukkit;
import org.bukkit.plugin.Plugin;

import java.util.logging.Logger;

/**
 * The binding to a running MCAgents, made by reflection.
 *
 * <p>MCPackage is not compiled against MCAgents and must never be: pinning it
 * to one MCAgents build would turn every MCAgents release into a
 * {@code NoClassDefFoundError} here. The plugin and its provider are resolved
 * once at enable time; when anything is missing the bridge reports
 * {@link #isAvailable()} as false and MCPackage keeps working without an agent.</p>
 *
 * <p><strong>MCAgents is optional.</strong> Without it the package commands run
 * the same; with it, the twenty-five AI tools are registered.</p>
 */
public final class MCAgentsBridge {

    /**
     * The plugin name to look for on the running server.
     */
    public static final String PLUGIN_NAME = "MCAgents";

    /**
     * The plugin logger.
     */
    private final Logger logger;

    /**
     * The running MCAgents plugin; null until {@link #bind()} succeeds.
     */
    private Plugin plugin;

    /**
     * The provider every call goes through; null until {@link #bind()} succeeds.
     */
    private Object provider;

    /**
     * Builds an unbound bridge.
     *
     * @param logger The plugin logger.
     */
    public MCAgentsBridge(Logger logger) {
        this.logger = logger;
    }

    /**
     * Binds to the running MCAgents, if there is one.
     *
     * @return True when the binding succeeded.
     */
    public boolean bind() {
        Plugin found = Bukkit.getPluginManager().getPlugin(PLUGIN_NAME);
        if (found == null || !found.isEnabled()) {
            this.logger.info(PLUGIN_NAME + " is not running; MCPackage registers no AI tools.");
            return false;
        }
        try {
            Object resolvedProvider = found.getClass().getMethod("getProvider").invoke(found);
            if (resolvedProvider == null) {
                this.logger.warning(PLUGIN_NAME + " exposes no provider; MCPackage registers no AI tools.");
                return false;
            }
            this.plugin = found;
            this.provider = resolvedProvider;
            this.logger.info("Bound to " + PLUGIN_NAME + " " + found.getDescription().getVersion() + ".");
            return true;
        } catch (ReflectiveOperationException | RuntimeException | LinkageError e) {
            this.logger.warning("Could not bind to " + PLUGIN_NAME + ": " + e + ". MCPackage registers no AI tools.");
            return false;
        }
    }

    /**
     * Reports whether an agent is available.
     *
     * @return True once {@link #bind()} has succeeded and MCAgents is still enabled.
     */
    public boolean isAvailable() {
        return this.provider != null && this.plugin.isEnabled();
    }

    /**
     * Gets the bound MCAgents plugin, for {@link MCAgentsToolRegistrar} only.
     *
     * @return The plugin, or null when the bridge never bound.
     */
    Plugin plugin() {
        return this.plugin;
    }

    /**
     * Gets the bound MCAgents provider, for {@link MCAgentsToolRegistrar} only.
     *
     * @return The provider, or null when the bridge never bound.
     */
    Object provider() {
        return this.provider;
    }
}
