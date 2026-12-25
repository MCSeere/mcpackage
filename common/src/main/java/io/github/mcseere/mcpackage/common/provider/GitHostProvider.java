package io.github.mcseere.mcpackage.common.provider;

import io.github.mcengine.mclibs.api.git.GitAsset;
import io.github.mcengine.mclibs.api.git.GitHost;
import io.github.mcengine.mclibs.api.git.GitRelease;
import io.github.mcengine.mclibs.api.git.GitRepository;
import io.github.mcengine.mclibs.common.MCLibsGitProvider;
import io.github.mcengine.mclibs.common.http.HttpTransport;
import io.github.mcengine.mclibs.common.http.RestClient;
import io.github.mcengine.mclibs.common.json.Json;
import io.github.mcseere.mcpackage.api.ProviderException;
import io.github.mcseere.mcpackage.api.ProviderException.Reason;
import io.github.mcseere.mcpackage.api.model.PackageDependency;
import io.github.mcseere.mcpackage.api.model.PackageFile;
import io.github.mcseere.mcpackage.api.model.PackageInfo;
import io.github.mcseere.mcpackage.api.model.PackageVersion;
import io.github.mcseere.mcpackage.api.model.PlatformType;
import io.github.mcseere.mcpackage.api.model.ProviderSettings;
import io.github.mcseere.mcpackage.common.descriptor.PluginDescriptorParser;
import io.github.mcseere.mcpackage.common.descriptor.ReadmeDependencyParser;
import io.github.mcseere.mcpackage.common.http.HttpErrors;

import java.net.URI;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.CompletableFuture;
import java.util.function.Supplier;
import java.util.regex.Pattern;

import static io.github.mcseere.mcpackage.common.provider.ProviderCalls.firstPresent;
import static io.github.mcseere.mcpackage.common.provider.ProviderCalls.guarded;
import static io.github.mcseere.mcpackage.common.provider.ProviderCalls.require;

/**
 * GitHub and GitLab releases, read through the MCLibs {@link GitHost}.
 *
 * <p>A version is a release tag and its files are the release's assets.
 * Dependencies come from the repository's descriptor at that tag, then the
 * release jar's own descriptor, then the README.</p>
 */
public final class GitHostProvider extends AbstractProvider {

    /**
     * Where a repository's descriptor is looked for, in order.
     */
    private static final List<String> DESCRIPTOR_PATHS = List.of(
            "src/main/resources/paper-plugin.yml", "src/main/resources/plugin.yml", "paper-plugin.yml", "plugin.yml");

    /**
     * What a GitHub project id must look like.
     */
    private static final Pattern GITHUB_REPOSITORY = Pattern.compile("[A-Za-z0-9_.-]+/[A-Za-z0-9_.-]+");

    /**
     * Reads the repositories.
     */
    private final GitHost host;

    /**
     * Reads the checksum GitHub keeps per asset; null for GitLab, which has none.
     */
    private final ProviderRequests assets;

    /**
     * Builds the provider.
     *
     * @param platform The platform served, {@code GITHUB} or {@code GITLAB}.
     * @param host     Reads the repositories.
     * @param assets   Reads the checksum of an asset; null when the platform has none.
     */
    private GitHostProvider(PlatformType platform, GitHost host, ProviderRequests assets) {
        super(platform);
        this.host = host;
        this.assets = assets;
    }

    /**
     * Builds the GitHub provider. A project is {@code owner/repo}.
     *
     * @param transport Sends the requests.
     * @param settings  The base URL and token.
     * @param userAgent The {@code User-Agent} sent with every request.
     * @return The provider.
     */
    public static GitHostProvider github(HttpTransport transport, ProviderSettings settings, String userAgent) {
        return new GitHostProvider(PlatformType.GITHUB,
                MCLibsGitProvider.gitHub(transport, settings.baseUrl(), settings.token(), userAgent),
                new ProviderRequests(PlatformType.GITHUB.displayName(), new RestClient(transport, settings.baseUrl(), userAgent,
                        () -> settings.hasToken() ? Map.of("Authorization", "Bearer " + settings.token()) : Map.of())));
    }

    /**
     * Builds the GitLab provider. A project is its numeric id or its
     * {@code group/project} path.
     *
     * @param transport Sends the requests.
     * @param settings  The base URL and token.
     * @param userAgent The {@code User-Agent} sent with every request.
     * @return The provider.
     */
    public static GitHostProvider gitlab(HttpTransport transport, ProviderSettings settings, String userAgent) {
        return new GitHostProvider(PlatformType.GITLAB,
                MCLibsGitProvider.gitLab(transport, settings.baseUrl(), settings.token(), userAgent), null);
    }

    @Override
    public CompletableFuture<List<PackageInfo>> search(String query, int limit) {
        return guarded(() -> {
            String text = require(query, "The search query");
            // GitHub holds far more than plugins, so only repositories tagged as one are found.
            String search = (platform() == PlatformType.GITHUB) ? text + " topic:minecraft-plugin" : text;
            return HttpErrors.explained(name(), "a search for '" + query + "'", () -> this.host.search(search, limit))
                    .thenApply(found -> found.stream().map(this::toInfo).toList());
        });
    }

    @Override
    public CompletableFuture<PackageVersion> latestVersion(String projectId) {
        return guarded(() -> {
            String project = project(projectId);
            return release(project, "a latest release of " + project, () -> this.host.latestRelease(project));
        });
    }

    @Override
    public CompletableFuture<PackageVersion> version(String projectId, String version) {
        return guarded(() -> {
            String project = project(projectId);
            String tag = require(version, "The tag");
            return release(project, "release " + tag + " of " + project, () -> this.host.release(project, tag));
        });
    }

    @Override
    public CompletableFuture<List<PackageDependency>> dependencies(String projectId, String version) {
        return resolve(projectId, version).thenCompose(resolved -> {
            String project = resolved.projectId();
            String tag = resolved.versionId();
            List<Supplier<CompletableFuture<Optional<List<PackageDependency>>>>> lookups = new ArrayList<>();
            for (String path : DESCRIPTOR_PATHS) {
                lookups.add(() -> HttpErrors.explained(name(), path, () -> this.host.file(project, tag, path))
                        .thenApply(text -> text.map(PluginDescriptorParser::parse)));
            }
            if (resolved.jar().isPresent()) {
                lookups.add(() -> dependenciesFromJar(resolved).thenApply(Optional::of));
            }
            lookups.add(() -> HttpErrors.explained(name(), "a README", () -> this.host.readme(project, tag))
                    .thenApply(text -> text.map(ReadmeDependencyParser::parse)));
            return firstPresent(lookups).thenApply(found -> found.orElse(List.of()));
        });
    }

    @Override
    protected CompletableFuture<JarPayload> fetchFile(PackageVersion version, PackageFile file) {
        return HttpErrors.explained(name(), file.name(), () -> this.host.download(file.url()))
                .thenApply(bytes -> new JarPayload(bytes, file.name()));
    }

    /**
     * Reads the asset's {@code digest}, which the MCLibs asset does not carry.
     */
    @Override
    protected CompletableFuture<String> publishedHash(PackageFile file) {
        if (this.assets == null) {
            return super.publishedHash(file);
        }
        return HttpErrors.explained(name(), "the checksum of " + file.name(),
                () -> this.assets.get(URI.create(file.url()), "application/json", "the checksum of " + file.name())
                        .thenApply(result -> Json.parse(result.text()).get("digest").text()));
    }

    /**
     * Reads a release that has to exist.
     *
     * @param project The project.
     * @param what    What is being fetched, for messages.
     * @param request The request.
     * @return A future completing with the version.
     */
    private CompletableFuture<PackageVersion> release(String project, String what,
                                                      Supplier<CompletableFuture<Optional<GitRelease>>> request) {
        return HttpErrors.explained(name(), what, request).thenApply(release -> release
                .map(found -> toVersion(project, found))
                .orElseThrow(() -> new ProviderException(Reason.NOT_FOUND, name() + " has no " + what + ".")));
    }

    /**
     * Converts a release.
     *
     * @param project The project.
     * @param release The release.
     * @return The version.
     */
    private PackageVersion toVersion(String project, GitRelease release) {
        List<PackageFile> files = new ArrayList<>();
        for (GitAsset asset : release.assets()) {
            files.add(new PackageFile(asset.name(), asset.url(), asset.size(), ""));
        }
        return new PackageVersion(platform(), project, release.tag(), release.tag(), release.publishedAt(), files);
    }

    /**
     * Converts a repository.
     *
     * @param found The repository.
     * @return The project.
     */
    private PackageInfo toInfo(GitRepository found) {
        return new PackageInfo(platform(), found.path(), found.name(), found.owner(), found.description(), found.url(),
                found.stars());
    }

    /**
     * Checks a project id.
     *
     * @param projectId The id.
     * @return The id, stripped.
     */
    private String project(String projectId) {
        String project = require(projectId, "The project");
        if (platform() == PlatformType.GITHUB && !GITHUB_REPOSITORY.matcher(project).matches()) {
            throw new ProviderException(Reason.INVALID_INPUT,
                    "A GitHub project is written owner/repo, not '" + project + "'.");
        }
        return project;
    }
}
