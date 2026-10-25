package io.github.mcseere.mcpackage.tools;

import io.github.mcseere.mcpackage.api.Permissions;
import io.github.mcseere.mcpackage.api.ProviderException;
import io.github.mcseere.mcpackage.api.ProviderException.Reason;
import io.github.mcseere.mcpackage.api.model.InstalledPackage;
import io.github.mcseere.mcpackage.api.model.PlatformType;
import io.github.mcseere.mcpackage.common.provider.JarFiles;
import io.github.mcseere.mcpackage.common.report.RunReport;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;

/**
 * Record: writes an installed jar into one platform's state file, so
 * {@code /package update} keeps it current. It changes the server's records,
 * so it needs {@value Permissions#INSTALL}.
 *
 * <p>The download tool leaves recording to this tool. A project already
 * recorded is replaced rather than added again, so recording twice never
 * duplicates an entry. The jar must already be in the plugins folder.</p>
 */
public abstract class AbstractRecordTool extends AbstractPlatformTool {

    /**
     * Builds the tool.
     *
     * @param port        The server side the tool writes through.
     * @param platform    The platform whose state file is written.
     * @param projectHint How the platform addresses a project.
     */
    protected AbstractRecordTool(PackageToolPort port, PlatformType platform, String projectHint) {
        super(port, platform, projectHint);
    }

    @Override
    protected final String operation() {
        return "record";
    }

    @Override
    protected final String permission() {
        return Permissions.INSTALL;
    }

    @Override
    public String getDescription() {
        return "Records a " + platform().displayName() + " plugin jar already in the server's plugins folder in "
                + platform().stateFile() + ", so /package update keeps it current. Call it after mcpackage_"
                + platform().id() + "_download with the project, version and file name that answer gives. Recording a "
                + "project again replaces its earlier record.";
    }

    @Override
    public String getParametersJsonSchema() {
        return "{\"type\": \"object\", \"properties\": {"
                + "\"project\": {\"type\": \"string\", \"description\": \"The " + platform().displayName()
                + " project: " + projectHint() + ".\"}, "
                + "\"version\": {\"type\": \"string\", \"description\": \"The version that was installed.\"}, "
                + "\"file_name\": {\"type\": \"string\", \"description\": \"The jar's file name in the plugins folder.\"}"
                + "}, \"required\": [\"project\", \"version\", \"file_name\"]}";
    }

    @Override
    protected final CompletableFuture<String> run(Map<String, Object> arguments, ToolCaller caller) {
        String project = ToolArguments.required(arguments, "project");
        String version = ToolArguments.required(arguments, "version");
        String fileName = ToolArguments.required(arguments, "file_name");
        if (!JarFiles.safeName(fileName, fileName).equals(fileName)) {
            throw new ProviderException(Reason.INVALID_INPUT, "The 'file_name' argument must be a plain .jar file name, "
                    + "such as " + JarFiles.safeName(fileName, "Plugin") + ".");
        }
        InstalledPackage record = new InstalledPackage(platform(), project, version, version, fileName,
                Instant.now().toString());
        port().recordPackage(record);
        Recorded report = new Recorded(record);
        port().log(caller, report);
        return CompletableFuture.completedFuture(report.summary());
    }

    /**
     * A record written, as the run log and the AI see it.
     *
     * @param record The record.
     */
    private record Recorded(InstalledPackage record) implements RunReport {

        @Override
        public String action() {
            return "record";
        }

        @Override
        public String summary() {
            return this.record.platform().displayName() + " " + this.record.projectId() + ": recorded "
                    + this.record.version() + " as " + this.record.fileName() + " in " + this.record.platform().stateFile()
                    + "; /package update now keeps it current.";
        }

        @Override
        public List<String> lines() {
            return List.of();
        }

        @Override
        public boolean hasFailures() {
            return false;
        }
    }
}
