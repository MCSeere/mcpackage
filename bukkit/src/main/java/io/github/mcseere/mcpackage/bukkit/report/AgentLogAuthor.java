package io.github.mcseere.mcpackage.bukkit.report;

import io.github.mcseere.mcpackage.bukkit.bridge.mcagents.MCAgentsBridge;
import io.github.mcseere.mcpackage.bukkit.config.AgentsSettings;
import io.github.mcseere.mcpackage.common.Failures;
import io.github.mcseere.mcpackage.common.report.RunReport;

import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;

/**
 * Writes a run's log entry, with the agent when one is available.
 *
 * <p>The agent is asked, as the server and without tools, on the model and key
 * named by the {@code agents} block ({@code global} meaning MCAgents' own), to
 * write a short entry for an operator from the run's report. Its text leads the entry and the
 * report itself always follows, so the log stays complete and factual whatever
 * the agent writes. When there is no agent, it is turned off, or it fails or
 * takes too long, the entry is the report alone with a note saying why.</p>
 */
public final class AgentLogAuthor {

    /**
     * How long the agent may take before the entry is written without it.
     */
    private static final long AGENT_TIMEOUT_SECONDS = 90;

    /**
     * The bridge to MCAgents.
     */
    private final MCAgentsBridge bridge;

    /**
     * True when the configuration lets the agent write entries.
     */
    private final boolean enabled;

    /**
     * The model and key the agent runs on.
     */
    private final AgentsSettings agents;

    /**
     * Builds the author.
     *
     * @param bridge  The bridge to MCAgents.
     * @param enabled True when the configuration lets the agent write entries.
     * @param agents  The model and key the agent runs on.
     */
    public AgentLogAuthor(MCAgentsBridge bridge, boolean enabled, AgentsSettings agents) {
        this.bridge = bridge;
        this.enabled = enabled;
        this.agents = agents;
    }

    /**
     * Writes the entry for a run.
     *
     * @param report The run's report.
     * @param sender Who ran it.
     * @return A future completing with the entry's Markdown; it never fails.
     */
    public CompletableFuture<String> compose(RunReport report, String sender) {
        String details = "### Report\n\n" + report.markdown();
        if (!this.enabled) {
            return CompletableFuture.completedFuture("_Agent log writing is off in config.yml._\n\n" + details);
        }
        if (!this.bridge.isAvailable()) {
            return CompletableFuture.completedFuture("_Written without an agent: MCAgents is not running._\n\n" + details);
        }
        return this.bridge.askAsServer(prompt(report, sender), this.agents)
                .orTimeout(AGENT_TIMEOUT_SECONDS, TimeUnit.SECONDS)
                .thenApply(text -> text.isBlank()
                        ? "_The agent returned no text._\n\n" + details
                        : text.strip() + "\n\n" + details + "\n_Entry written by MCAgents._")
                .exceptionally(e -> "_Written without an agent: " + Failures.message(e) + "_\n\n" + details);
    }

    /**
     * Builds the prompt the agent writes the entry from.
     *
     * @param report The run's report.
     * @param sender Who ran it.
     * @return The prompt.
     */
    static String prompt(RunReport report, String sender) {
        return "You write the run log of MCPackage, a Minecraft server plugin manager. Write a short Markdown log "
                + "entry, at most eight lines and without a heading, for the server operator about this '"
                + report.action() + "' run started by " + sender + ". Say what changed, what failed and why, and "
                + "what the operator should do next, such as restarting the server to apply updates or installing a "
                + "missing required dependency. Use only facts from the report below.\n\nReport:\n" + report.markdown();
    }
}
