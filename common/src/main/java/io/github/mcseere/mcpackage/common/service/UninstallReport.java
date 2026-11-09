package io.github.mcseere.mcpackage.common.service;

import io.github.mcseere.mcpackage.api.model.PlatformType;
import io.github.mcseere.mcpackage.common.report.RunReport;

import java.util.List;

/**
 * The outcome of one {@code /package uninstall}.
 *
 * @param platform  The platform the project was recorded on.
 * @param projectId The project.
 * @param success   True when its record was removed.
 * @param message   What happened, in one sentence.
 * @param notes     Further lines: a discarded staged update, a jar to delete by hand.
 */
public record UninstallReport(PlatformType platform, String projectId, boolean success, String message,
                              List<String> notes) implements RunReport {

    /**
     * Copies the notes so the report cannot change.
     */
    public UninstallReport {
        notes = List.copyOf(notes);
    }

    /**
     * Builds the report of an uninstall that did not happen.
     *
     * @param platform  The platform.
     * @param projectId The project.
     * @param message   Why.
     * @return The report.
     */
    public static UninstallReport failed(PlatformType platform, String projectId, String message) {
        return new UninstallReport(platform, projectId, false, message, List.of());
    }

    @Override
    public String action() {
        return "uninstall";
    }

    @Override
    public String summary() {
        return this.platform.displayName() + " " + this.projectId + ": " + this.message;
    }

    @Override
    public List<String> lines() {
        return this.notes;
    }

    @Override
    public boolean hasFailures() {
        return !this.success;
    }
}
