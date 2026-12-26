package io.github.mcseere.mcpackage.common;

import io.github.mcseere.mcpackage.common.state.LatestVersion;
import io.github.mcseere.mcpackage.common.state.LatestVersions;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/** The shared database in memory. */
public final class FakeLatestVersions implements LatestVersions {

    private final Map<String, LatestVersion> versions = new ConcurrentHashMap<>();

    @Override
    public Map<String, LatestVersion> all() {
        return Map.copyOf(this.versions);
    }

    @Override
    public void save(LatestVersion latest) {
        this.versions.put(LatestVersions.key(latest.plugin()), latest);
    }
}
