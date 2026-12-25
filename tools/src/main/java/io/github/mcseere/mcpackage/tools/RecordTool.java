package io.github.mcseere.mcpackage.tools;

import io.github.mcseere.mcpackage.common.MCPackageProvider;
import io.github.mcengine.mclibs.api.agent.ToolCaller;
import io.github.mcseere.mcpackage.api.Permissions;
import io.github.mcseere.mcpackage.api.ProviderException;
import io.github.mcseere.mcpackage.api.ProviderException.Reason;
import io.github.mcseere.mcpackage.api.model.InstalledPackage;
import io.github.mcseere.mcpackage.api.model.PlatformType;
import io.github.mcseere.mcpackage.common.provider.JarFiles;

import java.time.Instant;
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
final class RecordTool extends PlatformTool {

    /**
     * Builds the tool.
     *
     * @param packages    MCPackage's API.
     * @param port        The server side the tool writes through.
     * @param platform    The platform whose state file is written.
     * @param projectHint How the platform addresses a project.
     */
    RecordTool(MCPackageProvider packages, PackageToolPort port, PlatformType platform, String projectHint) {
        super(packages, port, platform, projectHint);
    }

    @Override
    protected String operation() {
        return "record";
    }

    @Override
    protected String permission() {
        return Permissions.INSTALL;
    }

    @Override
    public boolean needsConfirmation() {
        return true;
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
    protected CompletableFuture<String> run(Map<String, Object> arguments, ToolCaller caller) {
        String project = required(arguments, "project");
        String version = required(arguments, "version");
        String fileName = required(arguments, "file_name");
        if (!JarFiles.safeName(fileName, fileName).equals(fileName)) {
            throw new ProviderException(Reason.INVALID_INPUT, "The 'file_name' argument must be a plain .jar file name, "
                    + "such as " + JarFiles.safeName(fileName, "Plugin") + ".");
        }
        InstalledPackage record = new InstalledPackage(platform(), project, version, version, fileName,
                Instant.now().toString());
        return packages().recordPackage(record).thenApply(done -> platform().displayName() + " " + project
                + ": recorded " + version + " as " + fileName + " in " + platform().stateFile()
                + "; /package update now keeps it current.");
    }
}
