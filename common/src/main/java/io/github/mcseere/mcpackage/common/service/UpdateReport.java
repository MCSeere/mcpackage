package io.github.mcseere.mcpackage.common.service;

import io.github.mcseere.mcpackage.api.model.InstalledPackage;
import io.github.mcseere.mcpackage.common.report.RunReport;

import java.util.ArrayList;
import java.util.List;

/**
 * The outcome of checking, and possibly updating, every recorded package.
 *
 * @param applied True when newer versions were downloaded, false for a check only.
 * @param entries One entry per recorded package.
 * @param unclear What is missing in each note that cannot be updated yet.
 * @param error   Why the run could not start; empty when it ran.
 */
public record UpdateReport(boolean applied, List<Entry> entries, List<String> unclear, String error) implements RunReport {

    /**
     * What happened to one package.
     */
    public enum Status {
        /** The installed version is the newest. */
        UP_TO_DATE,
        /** A newer version exists and was not downloaded. */
        AVAILABLE,
        /** A newer version was downloaded and waits for a restart. */
        UPDATED,
        /** The platform is disabled, so the package was not checked. */
        SKIPPED,
        /** Checking or downloading failed. */
        FAILED
    }

    /**
     * One recorded package's outcome.
     *
     * @param installed The record as it was before the run.
     * @param latest    The newest version found; empty when none was.
     * @param status    What happened.
     * @param message   Details, such as the error or where the jar was staged.
     */
    public record Entry(InstalledPackage installed, String latest, Status status, String message) {

        /**
         * Normalizes text fields so they are never null.
         */
        public Entry {
            latest = (latest == null) ? "" : latest;
            message = (message == null) ? "" : message;
        }
    }

    /**
     * Copies the entries so the report cannot change.
     */
    public UpdateReport {
        entries = List.copyOf(entries);
        unclear = List.copyOf(unclear);
        error = (error == null) ? "" : error;
    }

    /**
     * Counts the entries with one status.
     *
     * @param status The status.
     * @return The count.
     */
    public long count(Status status) {
        return this.entries.stream().filter(e -> e.status() == status).count();
    }

    @Override
    public String summary() {
        if (!this.error.isEmpty()) {
            return "The update did not run: " + this.error;
        }
        if (this.entries.isEmpty() && this.unclear.isEmpty()) {
            return "No plugin versions are known yet. Name them in /package chat, such as \"MCEconomy 3.6.0\", or install a"
                    + " plugin with /package install.";
        }
        return "Checked " + this.entries.size() + " package(s): " + count(Status.UPDATED) + " updated, "
                + count(Status.AVAILABLE) + " available, " + count(Status.UP_TO_DATE) + " up to date, "
                + count(Status.FAILED) + " failed, " + count(Status.SKIPPED) + " skipped."
                + (this.unclear.isEmpty() ? "" : " " + this.unclear.size() + " more need(s) your help: tell the agent in /package chat.")
                + (count(Status.UPDATED) > 0 ? " Restart the server to apply the updates." : "");
    }

    @Override
    public List<String> lines() {
        List<String> lines = new ArrayList<>();
        for (Entry entry : this.entries) {
            InstalledPackage p = entry.installed();
            StringBuilder line = new StringBuilder(p.platform().displayName()).append(' ').append(p.projectId())
                    .append(" (").append(p.fileName()).append("): ").append(p.version());
            if (!entry.latest().isEmpty() && entry.status() != Status.UP_TO_DATE) {
                line.append(" -> ").append(entry.latest());
            }
            line.append(" — ").append(entry.status().name().toLowerCase(java.util.Locale.ROOT).replace('_', ' '));
            if (!entry.message().isEmpty()) {
                line.append(": ").append(entry.message());
            }
            lines.add(line.toString());
        }
        this.unclear.forEach(line -> lines.add("Not checked: " + line));
        return List.copyOf(lines);
    }

    @Override
    public boolean hasFailures() {
        return !this.error.isEmpty() || count(Status.FAILED) > 0;
    }
}
