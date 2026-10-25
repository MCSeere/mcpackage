package io.github.mcseere.mcpackage.tools;

import io.github.mcseere.mcpackage.api.Permissions;
import io.github.mcseere.mcpackage.api.model.PlatformType;
import io.github.mcseere.mcpackage.common.service.InstallReport;

import java.util.Map;
import java.util.concurrent.CompletableFuture;

/**
 * Download: installs the one file the agent chose ({@code target_file}) of a
 * project's version from one platform into the plugins folder and logs the run.
 * It changes the server, so it needs {@value Permissions#INSTALL}.
 *
 * <p>It does not write the state file: the answer names the values to pass to
 * the platform's record tool ({@link AbstractRecordTool}), which does, so the
 * two tools never record one install twice.</p>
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
        return "Downloads one file of a " + platform().displayName() + " project's newest (or named) version into the "
                + "server's plugins folder. Pick the file yourself: call mcpackage_" + platform().id() + "_check_version "
                + "first and pass one of the file names it lists as target_file. It does not record the install: call "
                + "mcpackage_" + platform().id() + "_record afterwards with the values the answer gives, so /package update "
                + "keeps it current. The plugin loads on the next restart; required dependencies the server lacks are "
                + "listed. Changes the server: confirm the project with the discovery and dependency tools first.";
    }

    @Override
    public String getParametersJsonSchema() {
        return projectSchema("target_file", "The exact name of the file to download, one of the files "
                + "mcpackage_" + platform().id() + "_check_version lists for that version.");
    }

    @Override
    protected final CompletableFuture<String> run(Map<String, Object> arguments, ToolCaller caller) {
        String project = ToolArguments.required(arguments, "project");
        String version = ToolArguments.optional(arguments, "version");
        String targetFile = ToolArguments.required(arguments, "target_file");
        // Fails fast with a readable answer when the platform is disabled.
        provider();
        return port().install(platform(), project, version, targetFile).thenApply(report -> {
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
    private String format(InstallReport report) {
        StringBuilder out = new StringBuilder(report.success() ? "" : "Error: ").append(report.summary());
        for (String line : report.lines()) {
            out.append("\n- ").append(line);
        }
        report.record().filter(r -> !report.recorded()).ifPresent(r -> out.append("\nTo record it, call mcpackage_")
                .append(platform().id()).append("_record with project=").append(r.projectId())
                .append(", version=").append(r.version()).append(", file_name=").append(r.fileName()).append('.'));
        return out.toString();
    }
}
