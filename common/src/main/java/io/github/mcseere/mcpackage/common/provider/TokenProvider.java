package io.github.mcseere.mcpackage.common.provider;

import io.github.mcseere.mcpackage.api.IPlatformProvider;
import io.github.mcseere.mcpackage.api.model.DownloadResult;
import io.github.mcseere.mcpackage.api.model.PackageDependency;
import io.github.mcseere.mcpackage.api.model.PackageInfo;
import io.github.mcseere.mcpackage.api.model.PackageVersion;
import io.github.mcseere.mcpackage.api.model.PlatformType;
import io.github.mcseere.mcpackage.common.http.HttpErrors;

import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Function;

/**
 * Hands each request to a provider that sends the token of the project it is about.
 *
 * <p>The token is looked up for every request, so one that was just set counts without a reload. There is one provider
 * per token, because Hangar trades its key for a session that is worth keeping.</p>
 */
final class TokenProvider implements IPlatformProvider {

    private final PlatformType platform;
    private final PlatformTokenSource tokens;
    private final Function<String, IPlatformProvider> factory;
    private final Map<String, IPlatformProvider> providers = new ConcurrentHashMap<>();

    /**
     * Puts the tokens before a platform.
     *
     * @param platform The platform.
     * @param tokens   Finds the token.
     * @param factory  Makes the provider that sends a token.
     */
    TokenProvider(PlatformType platform, PlatformTokenSource tokens, Function<String, IPlatformProvider> factory) {
        this.platform = platform;
        this.tokens = tokens;
        this.factory = factory;
    }

    @Override
    public PlatformType platform() {
        return this.platform;
    }

    @Override
    public CompletableFuture<List<PackageInfo>> search(String query, int limit) {
        return with("", provider -> provider.search(query, limit));
    }

    @Override
    public CompletableFuture<PackageVersion> latestVersion(String projectId) {
        return with(projectId, provider -> provider.latestVersion(projectId));
    }

    @Override
    public CompletableFuture<PackageVersion> version(String projectId, String version) {
        return with(projectId, provider -> provider.version(projectId, version));
    }

    @Override
    public CompletableFuture<List<PackageDependency>> dependencies(String projectId, String version) {
        return with(projectId, provider -> provider.dependencies(projectId, version));
    }

    @Override
    public CompletableFuture<DownloadResult> download(String projectId, String version, String targetFile, Path directory,
                                                      String fileName) {
        return with(projectId, provider -> provider.download(projectId, version, targetFile, directory, fileName));
    }

    private <T> CompletableFuture<T> with(String projectId, Function<IPlatformProvider, CompletableFuture<T>> request) {
        return HttpErrors.explained(this.platform.displayName(), "the token",
                        () -> CompletableFuture.supplyAsync(() -> this.tokens.find(this.platform, projectId == null ? "" : projectId)))
                .thenCompose(token -> request.apply(this.providers.computeIfAbsent(token, this.factory)));
    }
}
