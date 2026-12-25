package io.github.mcseere.mcpackage.bukkit.config;

import io.github.mcengine.mclibs.api.agent.AgentsSettings;
import io.github.mcengine.mclibs.bukkit.agent.AgentsConfig;
import io.github.mcengine.mclibs.common.central.config.CentralUrlPolicy;
import io.github.mcseere.mcpackage.api.model.PlatformType;
import io.github.mcseere.mcpackage.api.model.ProviderSettings;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.FileConfiguration;

import java.time.Duration;
import java.util.Collections;
import java.util.EnumMap;
import java.util.Map;
import java.util.logging.Logger;

/**
 * The settings read from {@code config.yml}, once per enable or reload.
 *
 * <p>This is the central place platform tokens are read from: each platform's
 * {@code token} is handed to its provider only, and never logged or shown.</p>
 *
 * @param providers   Each enabled platform's base URL and token.
 * @param timeout     How long one HTTP request may take.
 * @param searchLimit The most results per platform a search shows.
 * @param agents      The key and per-modality models agent work runs on; {@code global} defers to MCAgents.
 */
public record PackageConfig(Map<PlatformType, ProviderSettings> providers, Duration timeout, int searchLimit,
                            AgentsSettings agents) {

    /**
     * Copies the provider map so the settings cannot change.
     */
    public PackageConfig {
        providers = Collections.unmodifiableMap(new EnumMap<>(providers));
    }

    /**
     * Reads the settings, falling back to safe defaults for anything missing.
     *
     * @param config The loaded {@code config.yml}.
     * @param logger Where a platform with an unsafe address is reported.
     * @return The settings.
     */
    public static PackageConfig from(FileConfiguration config, Logger logger) {
        Map<PlatformType, ProviderSettings> providers = new EnumMap<>(PlatformType.class);
        for (PlatformType platform : PlatformType.values()) {
            ConfigurationSection section = config.getConfigurationSection("platforms." + platform.id());
            if (section != null && !section.getBoolean("enabled", true)) {
                continue;
            }
            String baseUrl = (section == null) ? "" : section.getString("base_url", "");
            String token = (section == null) ? "" : section.getString("token", "");
            String address = (baseUrl == null || baseUrl.isBlank()) ? platform.defaultBaseUrl() : baseUrl;
            // The address rule is the same as for the central server: https, or http to this machine.
            if (CentralUrlPolicy.problem(address).isPresent()) {
                logger.severe("platforms." + platform.id() + ".base_url must start with https://, so "
                        + platform.displayName() + " is switched off.");
                continue;
            }
            providers.put(platform, new ProviderSettings(address, token));
        }
        long timeoutSeconds = Math.max(5, config.getLong("http.timeout_seconds", 30));
        int limit = Math.max(1, Math.min(25, config.getInt("search.limit", 5)));
        return new PackageConfig(providers, Duration.ofSeconds(timeoutSeconds), limit,
                AgentsConfig.read(config));
    }
}
