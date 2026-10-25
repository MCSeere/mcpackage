package io.github.mcseere.mcpackage.common.report;

import java.util.List;

/**
 * What a search, install or update run reports.
 *
 * <p>Every run reports in this one shape, so the command can send it to the
 * sender, an agent can be asked to write it up, and the log can record it,
 * without any of them knowing which run produced it.</p>
 */
public interface RunReport {

    /**
     * Gets the run's name, such as {@code update}.
     *
     * @return The action.
     */
    String action();

    /**
     * Gets a one-line outcome.
     *
     * @return The summary.
     */
    String summary();

    /**
     * Gets one line per item the run touched.
     *
     * @return The detail lines; may be empty.
     */
    List<String> lines();

    /**
     * Reports whether anything in the run failed.
     *
     * @return True when at least one item failed.
     */
    boolean hasFailures();

    /**
     * Renders the report as Markdown, for the log and for an agent.
     *
     * @return The Markdown.
     */
    default String markdown() {
        StringBuilder out = new StringBuilder(summary()).append('\n');
        if (!lines().isEmpty()) {
            out.append('\n');
            for (String line : lines()) {
                out.append("- ").append(line).append('\n');
            }
        }
        return out.toString();
    }
}
