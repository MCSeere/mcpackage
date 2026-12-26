package io.github.mcseere.mcpackage.common.service;

import io.github.mcseere.mcpackage.api.IPlatformProvider;
import io.github.mcseere.mcpackage.api.ProviderException;
import io.github.mcseere.mcpackage.api.ProviderException.Reason;
import io.github.mcseere.mcpackage.api.model.PackageDependency;
import io.github.mcseere.mcpackage.api.model.PackageInfo;
import io.github.mcseere.mcpackage.api.model.PackageVersion;
import io.github.mcseere.mcpackage.api.model.PlatformType;
import io.github.mcseere.mcpackage.common.provider.ProviderRegistry;

import java.util.List;
import java.util.Set;
import java.util.concurrent.CompletableFuture;
import java.util.function.Function;

/**
 * Asks one platform a question. A platform switched off in the settings answers
 * with a future failed by a {@link ProviderException}.
 */
public final class PlatformQueries {

    private final ProviderRegistry registry;

    /**
     * @param registry The enabled platform providers.
     */
    public PlatformQueries(ProviderRegistry registry) {
        this.registry = registry;
    }

    /**
     * @return The platforms that are switched on.
     */
    public Set<PlatformType> platforms() {
        return this.registry.platforms();
    }

    /** As {@link IPlatformProvider#search}. */
    public CompletableFuture<List<PackageInfo>> search(PlatformType platform, String query, int limit) {
        return ask(platform, provider -> provider.search(query, limit));
    }

    /** As {@link IPlatformProvider#latestVersion}. */
    public CompletableFuture<PackageVersion> latestVersion(PlatformType platform, String projectId) {
        return ask(platform, provider -> provider.latestVersion(projectId));
    }

    /** As {@link IPlatformProvider#version}. */
    public CompletableFuture<PackageVersion> version(PlatformType platform, String projectId, String version) {
        return ask(platform, provider -> provider.version(projectId, version));
    }

    /** As {@link IPlatformProvider#dependencies}. */
    public CompletableFuture<List<PackageDependency>> dependencies(PlatformType platform, String projectId,
                                                                   String version) {
        return ask(platform, provider -> provider.dependencies(projectId, version));
    }

    private <T> CompletableFuture<T> ask(PlatformType platform,
                                         Function<IPlatformProvider, CompletableFuture<T>> question) {
        return this.registry.get(platform).map(question).orElseGet(() -> CompletableFuture.failedFuture(
                new ProviderException(Reason.UNSUPPORTED,
                        platform.displayName() + " is disabled in the settings of MCPackage.")));
    }
}
