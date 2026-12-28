package io.github.mcseere.mcpackage.common.service;

import io.github.mcengine.mclibs.common.log.LogContext;
import io.github.mcengine.mclibs.common.log.LogDraft;
import io.github.mcengine.mclibs.common.log.PluginLog;
import io.github.mcseere.mcpackage.api.model.InstalledPackage;
import io.github.mcseere.mcpackage.api.model.PlatformType;
import io.github.mcseere.mcpackage.api.model.PluginNote;
import io.github.mcseere.mcpackage.common.Failures;

import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.function.BiConsumer;

/** Writes to the log what an operation did to the plugins of the server, once it has ended. */
public final class PackageLog {

    private final PluginLog log;

    /** @param log The log of MCPackage. */
    public PackageLog(PluginLog log) {
        this.log = log;
    }

    /**
     * @param platform  The platform it is taken from.
     * @param projectId The project.
     * @param running   The running installation.
     * @return The same installation.
     */
    public CompletableFuture<InstallReport> installed(PlatformType platform, String projectId,
                                                      CompletableFuture<InstallReport> running) {
        return after(running, (report, failure) -> {
            InstalledPackage installed = report == null ? null : report.installed();
            this.log.record(about("package.installed", platform, projectId)
                    .with("version", installed == null ? null : installed.version())
                    .with("file", installed == null ? null : installed.fileName())
                    .with("result", report == null ? "failed" : report.skipped() ? "skipped" : result(report.success()))
                    .with("reason", report == null ? message(failure) : report.success() ? null : report.message()));
        });
    }

    /**
     * @param platform  The platform it was taken from.
     * @param projectId The project.
     * @param running   The running removal.
     * @return The same removal.
     */
    public CompletableFuture<UninstallReport> uninstalled(PlatformType platform, String projectId,
                                                          CompletableFuture<UninstallReport> running) {
        return after(running, (report, failure) -> this.log.record(about("package.uninstalled", platform, projectId)
                .with("result", result(report != null && report.success()))
                .with("reason", report == null ? message(failure) : report.success() ? null : report.message())));
    }

    /**
     * Writes one entry about the check, and one for each plugin whose update was staged or failed.
     *
     * @param running The running update.
     * @return The same update.
     */
    public CompletableFuture<UpdateReport> updated(CompletableFuture<UpdateReport> running) {
        return after(running, (report, failure) -> {
            if (report == null) {
                this.log.record(LogDraft.operation("updates.checked").with("result", "failed").with("reason", message(failure)));
                return;
            }
            this.log.record(LogDraft.operation("updates.checked").with("apply", report.applied())
                    .with("checked", report.entries().size()).with("updated", report.count(UpdateReport.Status.UPDATED))
                    .with("available", report.count(UpdateReport.Status.AVAILABLE))
                    .with("failed", report.count(UpdateReport.Status.FAILED))
                    .with("unclear", report.unclear().size())
                    .with("result", result(report.error().isEmpty()))
                    .with("reason", report.error().isEmpty() ? null : report.error()));
            report.entries().forEach(this::entry);
        });
    }

    /**
     * @param recorded The record.
     * @param running  The running write.
     * @return The same write.
     */
    public CompletableFuture<Void> recorded(InstalledPackage recorded, CompletableFuture<Void> running) {
        return after(running, (done, failure) -> this.log.record(
                about("package.recorded", recorded.platform(), recorded.projectId())
                        .with("version", recorded.version()).with("file", recorded.fileName())
                        .with("result", result(failure == null)).with("reason", message(failure))));
    }

    /**
     * @param running The running write of the versions a person named.
     * @return The same write.
     */
    public CompletableFuture<List<PluginNote>> saved(CompletableFuture<List<PluginNote>> running) {
        return after(running, (notes, failure) -> {
            if (notes == null) {
                this.log.record(LogDraft.audit("version.saved").with("result", "failed").with("reason", message(failure)));
                return;
            }
            notes.forEach(note -> this.log.record(LogDraft.audit("version.saved").with("plugin", note.name())
                    .with("version", note.version()).with("result", "done")));
        });
    }

    private void entry(UpdateReport.Entry entry) {
        boolean updated = entry.status() == UpdateReport.Status.UPDATED;
        if (updated || entry.status() == UpdateReport.Status.FAILED) {
            this.log.record(about("package.updated", entry.installed().platform(), entry.installed().projectId())
                    .with("from", entry.installed().version()).with("to", entry.latest())
                    .with("result", result(updated)).with("reason", updated ? null : entry.message()));
        }
    }

    /** Runs in the context of the caller, whichever thread ends the operation. */
    private static <T> CompletableFuture<T> after(CompletableFuture<T> running, BiConsumer<T, Throwable> write) {
        LogContext now = LogContext.current();
        return running.whenComplete((answer, failure) -> now.run(() -> write.accept(answer, failure)));
    }

    private static LogDraft about(String type, PlatformType platform, String projectId) {
        return LogDraft.audit(type).with("platform", platform == null ? null : platform.id()).with("project", projectId);
    }

    private static String result(boolean done) {
        return done ? "done" : "failed";
    }

    private static String message(Throwable failure) {
        return failure == null ? null : Failures.message(failure);
    }
}
