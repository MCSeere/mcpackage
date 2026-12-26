package io.github.mcseere.mcpackage.common.service;

import io.github.mcseere.mcpackage.api.IPlatformProvider;
import io.github.mcseere.mcpackage.api.model.PackageInfo;
import io.github.mcseere.mcpackage.api.model.PlatformType;
import io.github.mcseere.mcpackage.common.Failures;
import io.github.mcseere.mcpackage.common.provider.ProviderRegistry;

import java.util.Collection;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;

/**
 * Searches several platforms at once.
 *
 * <p>The platforms are asked in parallel, and one failing — a rate limit, a
 * timeout — only fills its line of the report; the others still answer.</p>
 */
public final class SearchService {

    /**
     * The providers in use.
     */
    private final ProviderRegistry registry;

    /**
     * Builds the service.
     *
     * @param registry The providers in use.
     */
    public SearchService(ProviderRegistry registry) {
        this.registry = registry;
    }

    /**
     * Searches the given platforms.
     *
     * @param query     What to search for.
     * @param limit     The most results per platform.
     * @param platforms The platforms to ask; disabled ones are reported as failed.
     * @return A future completing with the report; it never fails.
     */
    public CompletableFuture<SearchReport> search(String query, int limit, Collection<PlatformType> platforms) {
        Map<PlatformType, List<PackageInfo>> results = new EnumMap<>(PlatformType.class);
        Map<PlatformType, String> errors = new EnumMap<>(PlatformType.class);
        CompletableFuture<?>[] calls = platforms.stream().distinct().map(platform -> {
            IPlatformProvider provider = this.registry.get(platform).orElse(null);
            if (provider == null) {
                synchronized (errors) {
                    errors.put(platform, platform.displayName() + " is disabled in the settings.");
                }
                return CompletableFuture.completedFuture(null);
            }
            return provider.search(query, limit).handle((found, failure) -> {
                synchronized (errors) {
                    if (failure != null) {
                        errors.put(platform, Failures.message(failure));
                    } else {
                        results.put(platform, found);
                    }
                }
                return null;
            });
        }).toArray(CompletableFuture[]::new);
        return CompletableFuture.allOf(calls).thenApply(done -> {
            synchronized (errors) {
                return new SearchReport(query, results, errors);
            }
        });
    }
}
