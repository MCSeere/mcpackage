package io.github.mcseere.mcpackage.tools;

import io.github.mcseere.mcpackage.api.Permissions;
import io.github.mcseere.mcpackage.api.model.PlatformType;
import io.github.mcseere.mcpackage.common.service.InstallReport;

import java.util.Map;
import java.util.concurrent.CompletableFuture;

/**
 * Download: installs a project's jar from one platform into the plugins
 * folder, records it in the platform's state file and logs the run. It changes
 * the server, so it needs {@value Permissions#INSTALL}.
 *
 * <p>The jar is never loaded: it starts on the next restart. A project already
 * installed by MCPackage, or a jar whose file name is already taken, is refused,
 * so the tool cannot overwrite a running plugin.</p>
 */
public abstract class AbstractDownloadTool extends AbstractPlatformTool {

    /**
     * Builds the tool.
     *
     * @param port        The server side the tool writes through.
     * @param platform    The platform downloaded from.
     * @param projectHint How the platform addresses a project.
     */
    protected AbstractDownloadTool(PackageToolPort port, PlatformType platform, String projectHint) {
        super(port, platform, projectHint);
    }

    @Override
    protected final String operation() {
        return "download";
    }

    @Override
    protected final String permission() {
        return Permissions.INSTALL;
    }

    @Override
    public String getDescription() {
        return "Downloads a " + platform().displayName() + " project's newest (or named) plugin jar into the server's "
                + "plugins folder and records it so /package update keeps it current. The plugin loads on the next "
                + "restart; required dependencies the server lacks are listed. Changes the server: confirm the project "
                + "with the discovery and dependency tools first.";
    }

    @Override
    public String getParametersJsonSchema() {
        return projectSchema();
    }

    @Override
    protected final CompletableFuture<String> run(Map<String, Object> arguments, ToolCaller caller) {
        String project = ToolArguments.required(arguments, "project");
        String version = ToolArguments.optional(arguments, "version");
        // Fails fast with a readable answer when the platform is disabled.
        provider();
        return port().install(platform(), project, version).thenApply(report -> {
            port().log(caller, report);
            return format(report);
        });
    }

    /**
     * Formats the install report for the AI.
     *
     * @param report The report.
     * @return The answer.
     */
    private static String format(InstallReport report) {
        StringBuilder out = new StringBuilder(report.success() ? "" : "Error: ").append(report.summary());
        for (String line : report.lines()) {
            out.append("\n- ").append(line);
        }
        return out.toString();
    }
}
