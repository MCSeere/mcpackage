package io.github.mcseere.mcpackage.tools;

import io.github.mcseere.mcpackage.common.MCPackageProvider;
import io.github.mcengine.mclibs.api.agent.ToolCaller;
import io.github.mcengine.mclibs.common.agent.ToolArguments;
import io.github.mcengine.mclibs.common.version.VersionComparator;
import io.github.mcseere.mcpackage.api.Permissions;
import io.github.mcseere.mcpackage.api.model.InstalledPackage;
import io.github.mcseere.mcpackage.api.model.PackageFile;
import io.github.mcseere.mcpackage.api.model.PackageVersion;
import io.github.mcseere.mcpackage.api.model.PlatformType;

import java.util.Map;
import java.util.Optional;
import java.util.concurrent.CompletableFuture;

/**
 * Version check: reads a project's newest (or a named) version on one
 * platform, lists every file attached to it so the agent can choose the
 * {@code target_file} to download, and compares it with what MCPackage
 * installed. Read-only, and needs {@value Permissions#SEARCH}.
 */
final class CheckVersionTool extends PlatformTool {

    /**
     * Builds the tool.
     *
     * @param packages    MCPackage's API.
     * @param port        The server side the tool reads from.
     * @param platform    The platform checked.
     * @param projectHint How the platform addresses a project.
     */
    CheckVersionTool(MCPackageProvider packages, PackageToolPort port, PlatformType platform, String projectHint) {
        super(packages, port, platform, projectHint);
    }

    @Override
    protected String operation() {
        return "check_version";
    }

    @Override
    protected String permission() {
        return Permissions.SEARCH;
    }

    @Override
    public String getDescription() {
        return "Checks a " + platform().displayName() + " project's newest version (or one named version): its version, "
                + "publish date, every file attached to it, and whether it is newer than the copy MCPackage installed on "
                + "this server. Pass one of the listed file names as target_file to mcpackage_" + platform().id()
                + "_download. Read-only.";
    }

    @Override
    public String getParametersJsonSchema() {
        return projectSchema();
    }

    @Override
    protected CompletableFuture<String> run(Map<String, Object> arguments, ToolCaller caller) {
        String project = required(arguments, "project");
        String version = ToolArguments.text(arguments, "version");
        CompletableFuture<PackageVersion> lookup = version.isEmpty()
                ? packages().latestVersion(platform(), project) : packages().version(platform(), project, version);
        // Records that cannot be read leave the answer without the installed version.
        return lookup.thenCompose(found -> packages().installedPackage(platform(), found.projectId())
                .exceptionally(failure -> Optional.empty())
                .thenApply(installed -> format(found, installed)));
    }

    /**
     * Formats the version for the AI.
     *
     * @param found     The version.
     * @param installed What MCPackage recorded for the project.
     * @return The answer.
     */
    private String format(PackageVersion found, Optional<InstalledPackage> installed) {
        StringBuilder out = new StringBuilder(platform().displayName()).append(' ').append(found.projectId())
                .append(": version ").append(found.version());
        if (!found.publishedAt().isEmpty()) {
            out.append(", published ").append(found.publishedAt());
        }
        out.append(". ");
        if (found.files().isEmpty()) {
            out.append("No files are attached. ");
        } else {
            out.append("Files (").append(found.files().size()).append("), by name for target_file:");
            for (PackageFile file : found.files()) {
                out.append("\n- ").append(file.name());
                if (file.size() >= 0) {
                    out.append(" (").append(file.size()).append(" bytes)");
                }
                if (!file.isJar()) {
                    out.append(" — not a jar");
                }
            }
            out.append('\n');
        }
        if (installed.isEmpty()) {
            out.append("MCPackage has not installed this project here.");
        } else {
            String current = installed.get().version();
            out.append("Installed here: ").append(current).append(" — ");
            out.append(VersionComparator.isNewer(found.version(), current) ? "an update is available."
                    : (VersionComparator.same(found.version(), current) ? "up to date." : "the installed copy is not older."));
        }
        return out.toString();
    }
}
