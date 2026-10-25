package io.github.mcseere.mcpackage.common.service;

import io.github.mcseere.mcpackage.api.model.PackageInfo;
import io.github.mcseere.mcpackage.api.model.PlatformType;
import io.github.mcseere.mcpackage.common.report.RunReport;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * The outcome of a search across platforms.
 *
 * @param query   What was searched for.
 * @param results Each platform's matches, for the platforms that answered.
 * @param errors  Each failed platform's error message.
 */
public record SearchReport(String query, Map<PlatformType, List<PackageInfo>> results,
                           Map<PlatformType, String> errors) implements RunReport {

    /**
     * Copies the maps so the report cannot change.
     */
    public SearchReport {
        results = Map.copyOf(results);
        errors = Map.copyOf(errors);
    }

    /**
     * Counts the matches across every platform.
     *
     * @return The total.
     */
    public int total() {
        return this.results.values().stream().mapToInt(List::size).sum();
    }

    @Override
    public String action() {
        return "search";
    }

    @Override
    public String summary() {
        return "Search for '" + this.query + "' found " + total() + " project(s) on " + this.results.size()
                + " platform(s)" + (this.errors.isEmpty() ? "." : "; " + this.errors.size() + " platform(s) failed.");
    }

    @Override
    public List<String> lines() {
        List<String> lines = new ArrayList<>();
        for (PlatformType platform : PlatformType.values()) {
            for (PackageInfo info : this.results.getOrDefault(platform, List.of())) {
                StringBuilder line = new StringBuilder(platform.displayName()).append(' ').append(info.projectId())
                        .append(" — ").append(info.name());
                if (!info.author().isEmpty()) {
                    line.append(" by ").append(info.author());
                }
                if (info.downloads() >= 0) {
                    line.append(" (").append(info.downloads()).append(')');
                }
                lines.add(line.toString());
            }
            if (this.errors.containsKey(platform)) {
                lines.add(platform.displayName() + " failed: " + this.errors.get(platform));
            }
        }
        return List.copyOf(lines);
    }

    @Override
    public boolean hasFailures() {
        return !this.errors.isEmpty();
    }
}
