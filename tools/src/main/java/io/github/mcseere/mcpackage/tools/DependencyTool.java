package io.github.mcseere.mcpackage.tools;

import io.github.mcseere.mcpackage.common.MCPackageProvider;
import io.github.mcengine.mclibs.api.agent.ToolCaller;
import io.github.mcengine.mclibs.common.agent.ToolArguments;
import io.github.mcseere.mcpackage.api.Permissions;
import io.github.mcseere.mcpackage.api.model.DependencyKind;
import io.github.mcseere.mcpackage.api.model.PackageDependency;
import io.github.mcseere.mcpackage.api.model.PlatformType;

import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.CompletableFuture;

/**
 * Dependency resolution: lists the plugins a version of a project on one
 * platform depends on, and which of them this server lacks. Read-only, and
 * needs {@value Permissions#SEARCH}.
 */
final class DependencyTool extends PlatformTool {

    /**
     * Where the platform's dependencies come from, for the AI.
     */
    private final String source;

    /**
     * Builds the tool.
     *
     * @param packages    MCPackage's API.
     * @param port        The server side the tool reads from.
     * @param platform    The platform read.
     * @param projectHint How the platform addresses a project.
     * @param source      Where the platform's dependencies come from.
     */
    DependencyTool(MCPackageProvider packages, PackageToolPort port, PlatformType platform, String projectHint, String source) {
        super(packages, port, platform, projectHint);
        this.source = source;
    }

    @Override
    protected String operation() {
        return "dependency";
    }

    @Override
    protected String permission() {
        return Permissions.SEARCH;
    }

    @Override
    public String getDescription() {
        return "Resolves the plugins a " + platform().displayName() + " project's newest (or named) version depends on, "
                + "read from " + this.source + ", marking each required, optional, incompatible or embedded and "
                + "saying whether this server already has it. Read-only.";
    }

    @Override
    public String getParametersJsonSchema() {
        return projectSchema();
    }

    @Override
    protected CompletableFuture<String> run(Map<String, Object> arguments, ToolCaller caller) {
        String project = required(arguments, "project");
        String version = ToolArguments.text(arguments, "version");
        return packages().dependencies(platform(), project, version).thenApply(found -> format(project, found));
    }

    /**
     * Formats the dependencies for the AI.
     *
     * @param project The project.
     * @param found   The dependencies.
     * @return The answer.
     */
    private String format(String project, List<PackageDependency> found) {
        if (found.isEmpty()) {
            return platform().displayName() + " " + project + " declares no dependencies.";
        }
        StringBuilder out = new StringBuilder(platform().displayName()).append(' ').append(project)
                .append(" depends on ").append(found.size()).append(" plugin(s):");
        int missing = 0;
        for (PackageDependency dependency : found) {
            boolean present = port().isPluginInstalled(dependency.name());
            out.append("\n- ").append(dependency.name());
            if (!dependency.projectId().isEmpty() && !dependency.projectId().equals(dependency.name())) {
                out.append(" [").append(dependency.projectId()).append(']');
            }
            out.append(" (").append(dependency.kind().name().toLowerCase(Locale.ROOT)).append(") — ")
                    .append(present ? "installed" : "not installed");
            if (dependency.kind() == DependencyKind.REQUIRED && !present) {
                missing++;
            }
        }
        if (missing > 0) {
            out.append("\n").append(missing).append(" required dependency(ies) must be installed before this plugin can load.");
        }
        return out.toString();
    }
}
