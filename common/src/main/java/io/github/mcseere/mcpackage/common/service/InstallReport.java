package io.github.mcseere.mcpackage.common.service;

import io.github.mcseere.mcpackage.api.model.DependencyKind;
import io.github.mcseere.mcpackage.api.model.InstalledPackage;
import io.github.mcseere.mcpackage.api.model.PackageDependency;
import io.github.mcseere.mcpackage.api.model.PlatformType;
import io.github.mcseere.mcpackage.common.report.RunReport;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * The outcome of installing one package.
 *
 * @param platform     The platform it came from.
 * @param projectId    The project.
 * @param success      True when the jar is in the plugins folder.
 * @param message      What happened, in one sentence.
 * @param dependencies What the installed version depends on.
 * @param missing      Required dependencies not installed on this server.
 * @param note         Why dependencies could not be read; empty when they were.
 * @param installed    What a state file record of the jar holds; null when nothing was installed.
 * @param recorded     True when that record was written to the state file.
 * @param skipped      True when nothing was done because the project is already installed.
 */
public record InstallReport(PlatformType platform, String projectId, boolean success, String message,
                            List<PackageDependency> dependencies, List<String> missing, String note,
                            InstalledPackage installed, boolean recorded, boolean skipped) implements RunReport {

    /**
     * Copies the lists so the report cannot change.
     */
    public InstallReport {
        dependencies = List.copyOf(dependencies);
        missing = List.copyOf(missing);
        note = (note == null) ? "" : note;
    }

    /**
     * Builds a report of an install that ran.
     *
     * @param platform     The platform it came from.
     * @param projectId    The project.
     * @param success      True when the jar is in the plugins folder.
     * @param message      What happened, in one sentence.
     * @param dependencies What the installed version depends on.
     * @param missing      Required dependencies not installed on this server.
     * @param note         Why dependencies could not be read; empty when they were.
     * @param installed    What a state file record of the jar holds; null when nothing was installed.
     * @param recorded     True when that record was written to the state file.
     */
    public InstallReport(PlatformType platform, String projectId, boolean success, String message,
                         List<PackageDependency> dependencies, List<String> missing, String note,
                         InstalledPackage installed, boolean recorded) {
        this(platform, projectId, success, message, dependencies, missing, note, installed, recorded, false);
    }

    /**
     * Gets what a state file record of the installed jar holds.
     *
     * @return The record, or empty when nothing was installed.
     */
    public Optional<InstalledPackage> record() {
        return Optional.ofNullable(this.installed);
    }

    /**
     * Builds the report of an install that did not happen.
     *
     * @param platform  The platform.
     * @param projectId The project.
     * @param message   Why.
     * @return The report.
     */
    public static InstallReport failed(PlatformType platform, String projectId, String message) {
        return new InstallReport(platform, projectId, false, message, List.of(), List.of(), "", null, false);
    }

    /**
     * Builds the report of an install skipped because the project is already
     * installed. It is not a failure: there is nothing to do.
     *
     * @param platform  The platform.
     * @param projectId The project.
     * @param message   What is installed.
     * @return The report.
     */
    public static InstallReport skipped(PlatformType platform, String projectId, String message) {
        return new InstallReport(platform, projectId, false, message, List.of(), List.of(), "", null, false, true);
    }

    @Override
    public String action() {
        return "install";
    }

    @Override
    public String summary() {
        return this.platform.displayName() + " " + this.projectId + ": " + this.message;
    }

    @Override
    public List<String> lines() {
        List<String> lines = new ArrayList<>();
        for (PackageDependency dependency : this.dependencies) {
            String state = this.missing.contains(dependency.name()) ? "NOT INSTALLED"
                    : (dependency.kind() == DependencyKind.REQUIRED ? "installed" : "");
            lines.add("Depends on " + dependency.name() + " (" + dependency.kind().name().toLowerCase(java.util.Locale.ROOT) + ")"
                    + (state.isEmpty() ? "" : " — " + state));
        }
        if (!this.missing.isEmpty()) {
            lines.add("Install the missing required plugin(s) before restarting: " + String.join(", ", this.missing) + ".");
        }
        if (!this.note.isEmpty()) {
            lines.add(this.note);
        }
        return List.copyOf(lines);
    }

    @Override
    public boolean hasFailures() {
        return !this.success && !this.skipped;
    }
}
