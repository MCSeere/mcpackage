package io.github.mcseere.mcpackage.tools;

import io.github.mcengine.mclibs.api.agent.AgentTool;
import io.github.mcengine.mclibs.api.agent.ToolCaller;
import io.github.mcengine.mclibs.common.agent.ToolArguments;
import io.github.mcseere.mcpackage.api.ProviderException;
import io.github.mcseere.mcpackage.api.ProviderException.Reason;
import io.github.mcseere.mcpackage.api.model.PlatformType;
import io.github.mcseere.mcpackage.common.MCPackageProvider;

import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;

/**
 * What every MCPackage tool shares: the port, the platform it serves, its
 * name, its category, and the guarded execution.
 *
 * <p>Each subclass owns one kind of work and serves whichever platform it is
 * built for.</p>
 */
abstract class PlatformTool implements AgentTool {

    /**
     * MCPackage's API.
     */
    private final MCPackageProvider packages;

    /**
     * The server side.
     */
    private final PackageToolPort port;

    /**
     * The platform the tool serves.
     */
    private final PlatformType platform;

    /**
     * How the platform addresses a project, for the AI.
     */
    private final String projectHint;

    /**
     * Builds the tool.
     *
     * @param packages    MCPackage's API.
     * @param port        The server side the tool reads from.
     * @param platform    The platform the tool serves.
     * @param projectHint How the platform addresses a project, for the AI.
     */
    PlatformTool(MCPackageProvider packages, PackageToolPort port, PlatformType platform, String projectHint) {
        this.packages = packages;
        this.port = port;
        this.platform = platform;
        this.projectHint = projectHint;
    }

    /**
     * Gets the operation part of the tool name, such as {@code download}.
     *
     * @return The operation.
     */
    protected abstract String operation();

    /**
     * Gets the node a caller must hold.
     *
     * @return The permission node.
     */
    protected abstract String permission();

    /**
     * Runs the tool's work for an allowed caller.
     *
     * @param arguments The AI's arguments.
     * @param caller    Who the call runs for.
     * @return A future completing with the answer.
     */
    protected abstract CompletableFuture<String> run(Map<String, Object> arguments, ToolCaller caller);

    @Override
    public final String getName() {
        return "mcpackage_" + this.platform.id() + "_" + operation();
    }

    @Override
    public final List<String> getCategories() {
        return List.of(PackageTools.CATEGORY_ID);
    }

    /**
     * Gates the tool on the node its own action already requires, so a player
     * without it is never offered the tool.
     *
     * @return the node.
     */
    @Override
    public final String getPermission() {
        return permission();
    }

    @Override
    public final CompletableFuture<String> execute(Map<String, Object> arguments, ToolCaller caller) {
        return ToolAccess.run(this.port, caller, permission(), () -> run(arguments, caller));
    }

    /**
     * Gets the server side.
     *
     * @return The port.
     */
    protected final PackageToolPort port() {
        return this.port;
    }

    /**
     * Gets the platform served.
     *
     * @return The platform.
     */
    protected final PlatformType platform() {
        return this.platform;
    }

    /**
     * Gets how the platform addresses a project.
     *
     * @return The hint.
     */
    protected final String projectHint() {
        return this.projectHint;
    }

    /**
     * @return MCPackage's API.
     */
    protected final MCPackageProvider packages() {
        return this.packages;
    }

    /**
     * Reads a required text argument.
     *
     * @param arguments The arguments.
     * @param name      The argument name.
     * @return The trimmed text.
     * @throws ProviderException When it is missing or blank.
     */
    protected static String required(Map<String, Object> arguments, String name) {
        String value = ToolArguments.text(arguments, name);
        if (value.isEmpty()) {
            throw new ProviderException(Reason.INVALID_INPUT, "The '" + name + "' argument is required.");
        }
        return value;
    }

    /**
     * Builds the schema of a tool taking a project and an optional version.
     *
     * @return The JSON schema.
     */
    protected final String projectSchema() {
        return projectSchema(null, null);
    }

    /**
     * Builds the schema of a tool taking a project, an optional version and
     * one more required text argument.
     *
     * @param extra       The extra argument's name; null for none.
     * @param description The extra argument's description, for the AI.
     * @return The JSON schema.
     */
    protected final String projectSchema(String extra, String description) {
        return "{\"type\": \"object\", \"properties\": {"
                + "\"project\": {\"type\": \"string\", \"description\": \"The " + this.platform.displayName()
                + " project: " + this.projectHint + ".\"}, "
                + "\"version\": {\"type\": \"string\", \"description\": \"The version or tag. Leave it out for the newest.\"}"
                + ((extra == null) ? "" : ", \"" + extra + "\": {\"type\": \"string\", \"description\": \"" + description + "\"}")
                + "}, \"required\": [\"project\"" + ((extra == null) ? "" : ", \"" + extra + "\"") + "]}";
    }
}
