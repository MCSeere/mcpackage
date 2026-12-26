package io.github.mcseere.mcpackage.common.state;

import java.util.Locale;
import java.util.Map;

/**
 * The newest version of each plugin that any server found, in the database the servers share. It never says what a
 * server runs: that is in its own {@link VersionNotes}. Every function blocks.
 */
public interface LatestVersions {

    /**
     * Reads them.
     *
     * @return The newest version by {@link #key}.
     */
    Map<String, LatestVersion> all();

    /**
     * Saves the newest version of a plugin in place of the one known so far.
     *
     * @param latest The version.
     */
    void save(LatestVersion latest);

    /**
     * Names a plugin the same way on every server.
     *
     * @param plugin The plugin name.
     * @return Its key.
     */
    static String key(String plugin) {
        return plugin.toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9_-]", "_");
    }
}
