package io.github.mcseere.mcpackage.tools;

import io.github.mcseere.mcpackage.common.MCPackageProvider;
import io.github.mcengine.mclibs.api.agent.ToolCaller;
import io.github.mcengine.mclibs.common.agent.ToolArguments;
import io.github.mcseere.mcpackage.api.Permissions;
import io.github.mcseere.mcpackage.api.model.PackageInfo;
import io.github.mcseere.mcpackage.api.model.PlatformType;

import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;

/**
 * Discovery: searches one platform for plugins. Read-only, and needs
 * {@value Permissions#SEARCH}.
 */
final class DiscoveryTool extends PlatformTool {

    /**
     * The most results one call returns.
     */
    static final int MAX_RESULTS = 25;

    /**
     * What the query means on this platform, for the AI.
     */
    private final String queryHint;

    /**
     * Builds the tool.
     *
     * @param packages    MCPackage's API.
     * @param port        The server side the tool reads from.
     * @param platform    The platform searched.
     * @param projectHint How the platform addresses a project.
     * @param queryHint   What the query means on this platform.
     */
    DiscoveryTool(MCPackageProvider packages, PackageToolPort port, PlatformType platform, String projectHint, String queryHint) {
        super(packages, port, platform, projectHint);
        this.queryHint = queryHint;
    }

    @Override
    protected String operation() {
        return "discovery";
    }

    @Override
    protected String permission() {
        return Permissions.SEARCH;
    }

    @Override
    public String getDescription() {
        return "Searches " + platform().displayName() + " for Minecraft server plugins and lists each match's project id ("
                + projectHint() + "), name, author, summary and popularity. Use the project id with the other "
                + platform().displayName() + " tools. Read-only.";
    }

    @Override
    public String getParametersJsonSchema() {
        return "{\"type\": \"object\", \"properties\": {"
                + "\"query\": {\"type\": \"string\", \"description\": \"" + this.queryHint + "\"}, "
                + "\"limit\": {\"type\": \"integer\", \"description\": \"The most results to return, 1 to " + MAX_RESULTS
                + ". Defaults to 10.\"}}, \"required\": [\"query\"]}";
    }

    @Override
    protected CompletableFuture<String> run(Map<String, Object> arguments, ToolCaller caller) {
        String query = required(arguments, "query");
        int limit = ToolArguments.integer(arguments, "limit", 10, 1, MAX_RESULTS);
        return packages().searchPlatform(platform(), query, limit).thenApply(found -> format(query, found));
    }

    /**
     * Formats the matches for the AI.
     *
     * @param query The query.
     * @param found The matches.
     * @return The answer.
     */
    private String format(String query, List<PackageInfo> found) {
        if (found.isEmpty()) {
            return "No " + platform().displayName() + " plugins match '" + query + "'.";
        }
        StringBuilder out = new StringBuilder("Found ").append(found.size()).append(' ').append(platform().displayName())
                .append(" project(s) for '").append(query).append("':");
        for (PackageInfo info : found) {
            out.append("\n- ").append(info.projectId()).append(" — ").append(info.name());
            if (!info.author().isEmpty()) {
                out.append(" by ").append(info.author());
            }
            if (!info.description().isEmpty()) {
                out.append(": ").append(info.description().replaceAll("\\s+", " ").strip());
            }
            if (info.downloads() >= 0) {
                out.append(" (").append(info.downloads()).append(')');
            }
        }
        return out.toString();
    }
}
