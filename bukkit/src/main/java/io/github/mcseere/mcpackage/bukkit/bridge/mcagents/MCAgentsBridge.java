package io.github.mcseere.mcpackage.bukkit.bridge.mcagents;

import io.github.mcseere.mcpackage.bukkit.config.AgentsSettings;
import io.github.mcseere.mcpackage.bukkit.config.MCAgentsGlobal;
import org.bukkit.Bukkit;
import org.bukkit.plugin.Plugin;

import java.lang.reflect.Constructor;
import java.lang.reflect.Method;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.logging.Logger;

/**
 * The binding to a running MCAgents, made by reflection.
 *
 * <p>MCPackage is not compiled against MCAgents and must never be: pinning it
 * to one MCAgents build would turn every MCAgents release into a
 * {@code NoClassDefFoundError} here. The plugin, its provider and the few
 * methods used are resolved once at enable time; when anything is missing the
 * bridge reports {@link #isAvailable()} as false and MCPackage keeps working
 * without an agent.</p>
 *
 * <p><strong>MCAgents is optional.</strong> Without it the package commands run
 * the same and the log is written from the plain report; with it, the agent
 * writes each log entry and the twenty-five AI tools are registered.</p>
 */
public final class MCAgentsBridge {

    /**
     * The plugin name to look for on the running server.
     */
    public static final String PLUGIN_NAME = "MCAgents";

    /**
     * The fully qualified provider class, written as a string on purpose.
     */
    private static final String PROVIDER_CLASS = "io.github.mcpaimon.mcagents.common.MCAgentsProvider";

    /**
     * The identifier MCAgents' plugins use for the server caller, so the
     * server's configured key and model are the ones used.
     */
    private static final String SERVER_ID = UUID.nameUUIDFromBytes("mcagents:server".getBytes(StandardCharsets.UTF_8)).toString();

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
     * The caller type of the server, read from the provider.
     */
    private String callerTypeServer = "server";

    /**
     * Where {@code global} agent settings are resolved.
     */
    private final AgentsSettings.Global global = new MCAgentsGlobal();

    /** {@code AICredential(String accountType, String accountUuid, String modelId, String token)}. */
    private Constructor<?> credential;

    /** {@code CompletableFuture<AIResponse> continueChat(AICredential, List, String)}. */
    private Method continueChat;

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
            this.logger.info(PLUGIN_NAME + " is not running; MCPackage works without an agent and registers no AI tools.");
            return false;
        }
        try {
            Object resolvedProvider = found.getClass().getMethod("getProvider").invoke(found);
            if (resolvedProvider == null) {
                this.logger.warning(PLUGIN_NAME + " exposes no provider; MCPackage works without an agent.");
                return false;
            }
            Class<?> providerClass = Class.forName(PROVIDER_CLASS, false, found.getClass().getClassLoader());
            Class<?> credentialClass = Class.forName(PROVIDER_CLASS + "$AICredential", false,
                    found.getClass().getClassLoader());
            this.credential = credentialClass.getConstructor(String.class, String.class, String.class, String.class);
            this.continueChat = providerClass.getMethod("continueChat", credentialClass, java.util.List.class, String.class);
            try {
                Object type = providerClass.getField("CALLER_TYPE_SERVER").get(null);
                if (type instanceof String s && !s.isBlank()) {
                    this.callerTypeServer = s;
                }
            } catch (ReflectiveOperationException e) {
                // An older MCAgents without the constant uses the default.
            }
            this.plugin = found;
            this.provider = resolvedProvider;
            this.logger.info("Bound to " + PLUGIN_NAME + " " + found.getDescription().getVersion() + ".");
            return true;
        } catch (ReflectiveOperationException | RuntimeException | LinkageError e) {
            this.logger.warning("Could not bind to " + PLUGIN_NAME + ": " + e + ". MCPackage works without an agent.");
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

    /**
     * Asks the agent one question as the server, without tools, on the model
     * and key the {@code agents} block names; {@code global} values are
     * MCAgents' own {@code agents.model} and {@code agents.token}. Nothing on
     * the server is changed.
     *
     * @param prompt The prompt.
     * @param agents The model and key to run on.
     * @return A future completing with the answer text; it fails when no agent
     *         is available, or no model or key resolves.
     */
    public CompletableFuture<String> askAsServer(String prompt, AgentsSettings agents) {
        if (!isAvailable()) {
            return CompletableFuture.failedFuture(new IllegalStateException(PLUGIN_NAME + " is not available."));
        }
        String modelId = agents.resolveModel(this.global);
        if (modelId.isBlank()) {
            return CompletableFuture.failedFuture(new IllegalStateException(
                    "no model is configured: set agents.model here or in " + PLUGIN_NAME + "'s config.yml"));
        }
        String token = agents.resolveToken(this.global);
        if (token.isBlank()) {
            return CompletableFuture.failedFuture(new IllegalStateException(
                    "no OpenRouter key is configured: set agents.token here or in " + PLUGIN_NAME + "'s config.yml"));
        }
        Object built;
        try {
            built = this.credential.newInstance(this.callerTypeServer, SERVER_ID, modelId, token);
        } catch (ReflectiveOperationException | RuntimeException e) {
            return CompletableFuture.failedFuture(e);
        }
        return invoke(this.continueChat, built, new ArrayList<>(), prompt)
                .thenApply(response -> read(response, "content"));
    }

    /**
     * Invokes a bound provider method whose result may be a future.
     *
     * @param method The method.
     * @param args   The arguments.
     * @return A future completing with the method's result.
     */
    private CompletableFuture<Object> invoke(Method method, Object... args) {
        try {
            Object result = method.invoke(this.provider, args);
            if (result instanceof CompletableFuture<?> future) {
                return future.thenApply(value -> (Object) value);
            }
            return CompletableFuture.completedFuture(result);
        } catch (ReflectiveOperationException | RuntimeException e) {
            return CompletableFuture.failedFuture((e.getCause() == null) ? e : e.getCause());
        }
    }

    /**
     * Reads a no-argument accessor as text.
     *
     * @param target The object.
     * @param name   The accessor.
     * @return The value as text, empty when absent.
     */
    private static String read(Object target, String name) {
        if (target == null) {
            return "";
        }
        try {
            Object value = target.getClass().getMethod(name).invoke(target);
            return (value == null) ? "" : value.toString();
        } catch (ReflectiveOperationException | RuntimeException e) {
            return "";
        }
    }
}
