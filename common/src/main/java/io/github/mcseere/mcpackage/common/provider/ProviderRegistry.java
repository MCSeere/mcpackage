package io.github.mcseere.mcpackage.common.provider;

import io.github.mcseere.mcpackage.api.IPlatformProvider;
import io.github.mcseere.mcpackage.api.model.PlatformType;
import io.github.mcseere.mcpackage.api.model.ProviderSettings;
import io.github.mcseere.mcpackage.common.http.HttpTransport;

import java.util.Collection;
import java.util.Collections;
import java.util.EnumMap;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

/**
 * The providers in use, one per enabled platform.
 */
public final class ProviderRegistry {

    /**
     * The providers, by platform.
     */
    private final Map<PlatformType, IPlatformProvider> providers;

    /**
     * Builds a registry over providers already made.
     *
     * @param providers The providers, by platform.
     */
    public ProviderRegistry(Map<PlatformType, IPlatformProvider> providers) {
        this.providers = Collections.unmodifiableMap(new EnumMap<>(providers));
    }

    /**
     * Builds every enabled platform's provider.
     *
     * @param transport Sends the requests.
     * @param settings  Each platform's settings; a platform left out is disabled.
     * @param userAgent The {@code User-Agent} sent with every request.
     * @return The registry.
     */
    public static ProviderRegistry create(HttpTransport transport, Map<PlatformType, ProviderSettings> settings, String userAgent) {
        Map<PlatformType, IPlatformProvider> providers = new EnumMap<>(PlatformType.class);
        settings.forEach((platform, value) -> providers.put(platform, switch (platform) {
            case GITHUB -> new GithubProvider(transport, value, userAgent);
            case GITLAB -> new GitlabProvider(transport, value, userAgent);
            case MODRINTH -> new ModrinthProvider(transport, value, userAgent);
            case HANGAR -> new HangarProvider(transport, value, userAgent);
            case SPIGOTMC -> new SpigotMCProvider(transport, value, userAgent);
        }));
        return new ProviderRegistry(providers);
    }

    /**
     * Gets one platform's provider.
     *
     * @param platform The platform.
     * @return The provider, or empty when the platform is disabled.
     */
    public Optional<IPlatformProvider> get(PlatformType platform) {
        return Optional.ofNullable(this.providers.get(platform));
    }

    /**
     * Gets the enabled platforms.
     *
     * @return The platforms, in declaration order.
     */
    public Set<PlatformType> platforms() {
        return this.providers.keySet();
    }

    /**
     * Gets every provider.
     *
     * @return The providers, in platform order.
     */
    public Collection<IPlatformProvider> all() {
        return this.providers.values();
    }
}
