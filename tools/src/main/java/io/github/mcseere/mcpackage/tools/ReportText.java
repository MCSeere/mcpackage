package io.github.mcseere.mcpackage.tools;

import io.github.mcseere.mcpackage.common.report.RunReport;

/** A run's report as the text a tool answers with. */
final class ReportText {

    private ReportText() {
    }

    static String of(RunReport report) {
        return report.lines().isEmpty() ? report.summary() : report.summary() + "\n" + String.join("\n", report.lines());
    }
}
