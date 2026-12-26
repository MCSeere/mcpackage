package io.github.mcseere.mcpackage.common.provider;

import io.github.mcengine.mclibs.common.http.HttpTransport;
import io.github.mcseere.mcpackage.api.IPlatformProvider;
import io.github.mcseere.mcpackage.api.model.PlatformType;
import io.github.mcseere.mcpackage.api.model.ProviderSettings;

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
     * @param addresses Each platform's API base URL; a platform left out is disabled.
     * @param tokens    Finds the token of each request.
     * @param userAgent The {@code User-Agent} sent with every request.
     * @return The registry.
     */
    public static ProviderRegistry create(HttpTransport transport, Map<PlatformType, String> addresses, PlatformTokenSource tokens,
                                          String userAgent) {
        Map<PlatformType, IPlatformProvider> providers = new EnumMap<>(PlatformType.class);
        addresses.forEach((platform, address) -> providers.put(platform, new TokenProvider(platform, tokens,
                token -> provider(platform, transport, new ProviderSettings(address, token), userAgent))));
        return new ProviderRegistry(providers);
    }

    private static IPlatformProvider provider(PlatformType platform, HttpTransport transport, ProviderSettings settings, String userAgent) {
        return switch (platform) {
            case GITHUB -> GitHostProvider.github(transport, settings, userAgent);
            case GITLAB -> GitHostProvider.gitlab(transport, settings, userAgent);
            case MODRINTH -> new ModrinthProvider(transport, settings, userAgent);
            case HANGAR -> new HangarProvider(transport, settings, userAgent);
            case SPIGOTMC -> new SpigotMCProvider(transport, settings, userAgent);
        };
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
}
