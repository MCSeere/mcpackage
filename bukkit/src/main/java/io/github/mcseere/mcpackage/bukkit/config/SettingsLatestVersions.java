package io.github.mcseere.mcpackage.bukkit.config;

import io.github.mcengine.mclibs.bukkit.settings.PluginSettings;
import io.github.mcseere.mcpackage.api.model.PlatformType;
import io.github.mcseere.mcpackage.common.state.LatestVersion;
import io.github.mcseere.mcpackage.common.state.LatestVersions;
import org.bukkit.configuration.ConfigurationSection;

import java.util.HashMap;
import java.util.Map;

/**
 * Keeps the newest versions in the database of MCLibs, below {@code latest} in the settings of MCPackage, so they need
 * no table and no connection of their own.
 *
 * @param settings The settings of MCPackage.
 */
public record SettingsLatestVersions(PluginSettings settings) implements LatestVersions {

    private static final String BLOCK = "latest";

    @Override
    public Map<String, LatestVersion> all() {
        ConfigurationSection block = this.settings.saved().getConfigurationSection(BLOCK);
        Map<String, LatestVersion> latest = new HashMap<>();
        if (block != null) {
            for (String key : block.getKeys(false)) {
                ConfigurationSection entry = block.getConfigurationSection(key);
                if (entry != null) {
                    PlatformType.fromId(entry.getString("platform")).ifPresent(platform -> latest.put(key, new LatestVersion(
                            entry.getString("plugin", key), platform, entry.getString("project", ""), entry.getString("version", ""))));
                }
            }
        }
        return latest;
    }

    @Override
    public void save(LatestVersion latest) {
        this.settings.set(BLOCK + '.' + LatestVersions.key(latest.plugin()), Map.of("plugin", latest.plugin(),
                "platform", latest.platform().id(), "project", latest.project(), "version", latest.version()));
    }
}
