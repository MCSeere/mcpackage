package io.github.mcseere.mcpackage.common;

import io.github.mcengine.mclibs.common.central.auth.Sha256;
import io.github.mcseere.mcpackage.api.ProviderException;
import io.github.mcseere.mcpackage.api.ProviderException.Reason;
import io.github.mcseere.mcpackage.api.model.DependencyKind;
import io.github.mcseere.mcpackage.api.model.DownloadResult;
import io.github.mcseere.mcpackage.api.model.PackageDependency;
import io.github.mcseere.mcpackage.api.model.PackageInfo;
import io.github.mcseere.mcpackage.api.model.PackageVersion;
import io.github.mcseere.mcpackage.api.model.PlatformType;
import io.github.mcseere.mcpackage.api.model.ProviderSettings;
import io.github.mcseere.mcpackage.common.http.HttpErrors;
import io.github.mcseere.mcpackage.common.provider.GitHostProvider;
import io.github.mcseere.mcpackage.common.provider.HangarProvider;
import io.github.mcseere.mcpackage.common.provider.ModrinthProvider;
import io.github.mcseere.mcpackage.common.provider.SpigotMCProvider;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Files;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.util.HexFormat;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ProviderTest {

    private static final String UA = "MCSeere-MCPackage/test";

    private static ProviderSettings settings(PlatformType platform, String token) {
        return new ProviderSettings(platform.defaultBaseUrl(), token);
    }

    private static <T> ProviderException failure(CompletableFuture<T> future) {
        Throwable thrown = assertThrows(Throwable.class, future::join);
        return (ProviderException) HttpErrors.unwrap(thrown);
    }

    @Test
    void githubSearchesVersionsAndDownloads(@TempDir Path dir) {
        byte[] jar = FakeTransport.jar("name: Econ\ndepend: [Vault]");
        FakeTransport http = new FakeTransport()
                .text("/search/repositories?q=econ%20topic%3Aminecraft-plugin", """
                        {"items": [{"full_name": "acme/econ", "name": "econ", "owner": {"login": "acme"},
                          "description": "Money", "html_url": "https://github.com/acme/econ", "stargazers_count": 7}]}""")
                .text("/repos/acme/econ/releases/latest", """
                        {"tag_name": "v1.2.0", "published_at": "2026-01-01T00:00:00Z",
                         "assets": [{"id": 5, "name": "notes.txt", "size": 3}, {"id": 9, "name": "Econ-1.2.0.jar", "size": -1}]}""")
                .text("application/json https://api.github.com/repos/acme/econ/releases/assets/9",
                        "{\"digest\": \"sha256:" + Sha256.hex(jar) + "\"}")
                .bytes("/releases/assets/9", jar);
        GitHostProvider github = GitHostProvider.github(http, settings(PlatformType.GITHUB, "secret"), UA);

        List<PackageInfo> found = github.search("econ", 5).join();
        assertEquals("acme/econ", found.get(0).projectId());
        assertEquals("Bearer secret", http.call("/search/").headers().get("Authorization"));

        PackageVersion latest = github.latestVersion("acme/econ").join();
        assertEquals("v1.2.0", latest.version());
        assertEquals("Econ-1.2.0.jar", latest.jar().orElseThrow().name());

        DownloadResult download = github.download("acme/econ", null, "Econ-1.2.0.jar", dir, null).join();
        assertEquals(dir.resolve("Econ.jar"), download.file());
        assertTrue(Files.exists(download.file()));
        assertTrue(download.verified());
        assertEquals(List.of("application/json", "application/octet-stream"), http.calls.stream()
                .filter(c -> c.uri().toString().endsWith("/releases/assets/9")).map(c -> c.headers().get("Accept")).toList());
        assertTrue(http.calls.stream().allMatch(c -> "Bearer secret".equals(c.headers().get("Authorization"))));

        // No descriptor in the repository, so the release jar's own plugin.yml answers.
        List<PackageDependency> deps = github.dependencies("acme/econ", null).join();
        assertEquals(List.of(new PackageDependency("Vault", "", DependencyKind.REQUIRED)), deps);
    }

    @Test
    void downloadsFetchExactlyTheNamedFile(@TempDir Path dir) {
        FakeTransport http = new FakeTransport()
                .text("/project/econ/version", """
                        [{"id": "AbC", "version_number": "3.1",
                          "files": [{"filename": "econ.jar", "url": "https://cdn/primary.jar", "primary": true},
                                    {"filename": "econ-folia.jar", "url": "https://cdn/folia.jar", "primary": false},
                                    {"filename": "econ.zip", "url": "https://cdn/econ.zip", "primary": false}]}]""")
                .bytes("https://cdn/folia.jar", FakeTransport.jar("name: EconFolia"));
        ModrinthProvider modrinth = new ModrinthProvider(http, settings(PlatformType.MODRINTH, ""), UA);
        PackageVersion latest = modrinth.latestVersion("econ").join();
        assertEquals(List.of("econ.jar", "econ-folia.jar", "econ.zip"), latest.fileNames());

        DownloadResult download = modrinth.download("econ", null, "ECON-FOLIA.jar", dir, null).join();
        assertEquals(dir.resolve("EconFolia.jar"), download.file());
        assertFalse(http.calls.stream().anyMatch(c -> c.uri().toString().contains("primary.jar")));

        ProviderException unknown = failure(modrinth.download("econ", null, "other.jar", dir, null));
        assertEquals(Reason.NOT_FOUND, unknown.reason());
        assertTrue(unknown.getMessage().contains("econ.jar, econ-folia.jar, econ.zip"), unknown.getMessage());
        assertEquals(Reason.INVALID_INPUT, failure(modrinth.download("econ", null, "econ.zip", dir, null)).reason());
        assertEquals(Reason.INVALID_INPUT, failure(modrinth.download("econ", null, " ", dir, null)).reason());
    }

    private static ModrinthProvider listing(byte[] served, String details) {
        return new ModrinthProvider(new FakeTransport()
                .text("/project/econ/version", "[{\"id\": \"A\", \"version_number\": \"1\", \"files\": [{\"filename\": \"econ.jar\", "
                        + "\"url\": \"https://cdn/econ.jar\"" + details + "}]}]")
                .bytes("https://cdn/econ.jar", served), settings(PlatformType.MODRINTH, ""), UA);
    }

    @Test
    void downloadsAreComparedWithWhatThePlatformLists(@TempDir Path dir) throws Exception {
        byte[] jar = FakeTransport.jar("name: Econ");
        String sha512 = HexFormat.of().formatHex(MessageDigest.getInstance("SHA-512").digest(jar));
        String hashes = ", \"hashes\": {\"sha512\": \"" + sha512 + "\"}";

        DownloadResult good = listing(jar, hashes).download("econ", null, "econ.jar", dir, null).join();
        assertTrue(good.verified());
        assertEquals(Sha256.hex(jar), good.sha256());
        assertFalse(listing(jar, "").download("econ", null, "econ.jar", dir, null).join().verified());

        Path empty = dir.resolve("empty");
        byte[] changed = FakeTransport.jar("name: Evil");
        assertEquals(Reason.INVALID_RESPONSE, failure(listing(changed, hashes).download("econ", null, "econ.jar", empty, null)).reason());
        assertEquals(Reason.INVALID_RESPONSE, failure(listing(jar, ", \"size\": 3").download("econ", null, "econ.jar", empty, null)).reason());
        assertFalse(Files.exists(empty));
    }

    @Test
    void jarsAreNeverFetchedOverPlainHttp(@TempDir Path dir) {
        FakeTransport http = new FakeTransport().text("/project/econ/version", """
                [{"id": "A", "version_number": "1", "files": [{"filename": "econ.jar", "url": "http://cdn/econ.jar"}]}]""");
        ModrinthProvider modrinth = new ModrinthProvider(http, settings(PlatformType.MODRINTH, ""), UA);
        assertEquals(Reason.UNSUPPORTED, failure(modrinth.download("econ", null, "econ.jar", dir, null)).reason());
        assertEquals(1, http.calls.size());
    }

    @Test
    void modrinthLatestIsTheNewestReleaseNeverBetaOrAlpha() {
        FakeTransport http = new FakeTransport()
                .text("/project/econ/version", """
                        [{"id": "A3", "version_number": "4.0-alpha.1", "version_type": "alpha",
                          "files": [{"filename": "econ-alpha.jar", "url": "u3", "primary": true}]},
                         {"id": "B2", "version_number": "3.2-beta.2", "version_type": "beta",
                          "files": [{"filename": "econ-beta.jar", "url": "u2", "primary": true}]},
                         {"id": "R1", "version_number": "3.1", "version_type": "release",
                          "files": [{"filename": "econ.jar", "url": "u1", "primary": true}]}]""");
        ModrinthProvider modrinth = new ModrinthProvider(http, settings(PlatformType.MODRINTH, ""), UA);

        PackageVersion latest = modrinth.latestVersion("econ").join();
        assertEquals("3.1", latest.version());
        assertEquals("R1", latest.versionId());
        // A version named exactly is still found, whatever its type.
        assertEquals("B2", modrinth.version("econ", "3.2-beta.2").join().versionId());
    }

    @Test
    void modrinthWithoutAReleaseRefusesRatherThanTakingABeta() {
        FakeTransport http = new FakeTransport()
                .text("/project/econ/version", """
                        [{"id": "B1", "version_number": "1.0-beta", "version_type": "beta",
                          "files": [{"filename": "econ.jar", "url": "u1", "primary": true}]}]""");
        ModrinthProvider modrinth = new ModrinthProvider(http, settings(PlatformType.MODRINTH, ""), UA);

        ProviderException none = failure(modrinth.latestVersion("econ"));
        assertEquals(Reason.NOT_FOUND, none.reason());
        assertTrue(none.getMessage().contains("no release version"), none.getMessage());
        assertTrue(none.getMessage().contains("1.0-beta"), none.getMessage());
    }

    @Test
    void githubRejectsBadIdsAndReportsRateLimits() {
        FakeTransport http = new FakeTransport()
                .answer("/releases/latest", 403, Map.of("x-ratelimit-remaining", List.of("0")), new byte[0]);
        GitHostProvider github = GitHostProvider.github(http, settings(PlatformType.GITHUB, ""), UA);
        assertEquals(Reason.INVALID_INPUT, failure(github.latestVersion("not a repo")).reason());
        assertEquals(Reason.RATE_LIMITED, failure(github.latestVersion("acme/econ")).reason());
        ProviderException none = failure(github.version("acme/econ", "v9"));
        assertEquals(Reason.NOT_FOUND, none.reason());
        assertEquals("GitHub has no release v9 of acme/econ.", none.getMessage());
        assertFalse(http.call("/releases/latest").headers().containsKey("Authorization"));
    }

    @Test
    void gitlabUsesTheReleaseDownloadEndpoint(@TempDir Path dir) {
        FakeTransport http = new FakeTransport()
                .text("/projects/acme%2Ftool/releases/permalink/latest", """
                        {"tag_name": "2.0.0", "released_at": "2026-02-02",
                         "assets": {"links": [{"name": "Tool.jar", "url": "https://x/other",
                           "direct_asset_url": "https://gitlab.com/acme/tool/-/releases/2.0.0/downloads/bin/Tool.jar"}]}}""")
                .bytes("/releases/2.0.0/downloads/bin/Tool.jar", FakeTransport.jar("name: Tool"));
        GitHostProvider gitlab = GitHostProvider.gitlab(http, settings(PlatformType.GITLAB, "tok"), UA);
        DownloadResult download = gitlab.download("acme/tool", "", "Tool.jar", dir, "Renamed.jar").join();
        assertEquals("2.0.0", download.version());
        assertEquals(dir.resolve("Renamed.jar"), download.file());
        assertEquals("tok", http.call("/downloads/bin/Tool.jar").headers().get("PRIVATE-TOKEN"));
    }

    @Test
    void modrinthReadsVersionsAndNamedDependencies() {
        FakeTransport http = new FakeTransport()
                .text("/project/econ/version", """
                        [{"id": "AbC", "version_number": "3.1", "date_published": "2026-03-03",
                          "files": [{"filename": "econ-sources.jar", "url": "u1", "primary": false},
                                    {"filename": "econ.jar", "url": "u2", "primary": true}]}]""")
                .text("/version/AbC", """
                        {"dependencies": [{"project_id": "P1", "dependency_type": "required"},
                                          {"project_id": "P2", "dependency_type": "incompatible"}]}""")
                .text("/projects?ids=", "[{\"id\": \"P1\", \"title\": \"Vault\"}]");
        ModrinthProvider modrinth = new ModrinthProvider(http, settings(PlatformType.MODRINTH, ""), UA);
        PackageVersion latest = modrinth.latestVersion("econ").join();
        assertEquals("econ.jar", latest.jar().orElseThrow().name());
        assertEquals(latest, modrinth.version("econ", "3.1").join());
        assertEquals(List.of(new PackageDependency("Vault", "P1", DependencyKind.REQUIRED),
                new PackageDependency("P2", "P2", DependencyKind.INCOMPATIBLE)), modrinth.dependencies("econ", null).join());
        assertEquals(UA, http.call("/project/econ/version").headers().get("User-Agent"));
        assertEquals(Reason.NOT_FOUND, failure(modrinth.version("econ", "9.9")).reason());
    }

    @Test
    void hangarExchangesTheKeyAndReadsDependencies() {
        FakeTransport http = new FakeTransport()
                .text("/authenticate?apiKey=key", "{\"token\": \"jwt\", \"expiresIn\": 600000}")
                .text("/projects/Acme/Econ/versions?limit=1", """
                        {"result": [{"name": "4.0", "createdAt": "2026-04-04",
                          "downloads": {"PAPER": {"fileInfo": {"name": "Econ-4.0.jar", "sizeBytes": 12}}}}]}""")
                .text("/projects/Acme/Econ/versions/4.0", """
                        {"name": "4.0", "pluginDependencies": {"PAPER": [
                          {"name": "Vault", "required": true}, {"name": "PlaceholderAPI", "required": false}]}}""");
        HangarProvider hangar = new HangarProvider(http, settings(PlatformType.HANGAR, "key"), UA);
        assertEquals(List.of(new PackageDependency("Vault", "", DependencyKind.REQUIRED),
                new PackageDependency("PlaceholderAPI", "", DependencyKind.OPTIONAL)), hangar.dependencies("Acme/Econ", null).join());
        assertEquals("HangarAuth jwt", http.call("/versions/4.0").headers().get("Authorization"));
        assertEquals(1, http.calls.stream().filter(c -> c.uri().toString().contains("/authenticate")).count());
    }

    @Test
    void spigotNeedsAnAuthorIdAndServesOneJar(@TempDir Path dir) {
        FakeTransport http = new FakeTransport()
                .text("action=getResource&id=42", """
                        {"id": "42", "title": "Cool Plugin", "current_version": "1.5",
                         "author": {"id": "7", "username": "dev"}, "stats": {"downloads": "100"}}""")
                .bytes("/resources/42/download", FakeTransport.jar("name: Cool\nsoftdepend: [Vault]"));
        SpigotMCProvider spigot = new SpigotMCProvider(http, settings(PlatformType.SPIGOTMC, ""), UA);
        assertEquals(Reason.UNSUPPORTED, failure(spigot.search("cool", 5)).reason());
        assertEquals(Reason.INVALID_INPUT, failure(spigot.latestVersion("cool")).reason());
        assertEquals("1.5", spigot.latestVersion("42").join().version());
        assertEquals(Reason.UNSUPPORTED, failure(spigot.version("42", "1.4")).reason());
        DownloadResult download = spigot.download("42", null, "Cool-Plugin-1.5.jar", dir, null).join();
        assertEquals("Cool.jar", download.file().getFileName().toString());
        assertEquals(List.of(new PackageDependency("Vault", "", DependencyKind.OPTIONAL)), spigot.dependencies("42", null).join());
    }

    @Test
    void spigotReportsABrowserCheckReadably(@TempDir Path dir) {
        FakeTransport http = new FakeTransport()
                .text("action=getResource&id=42", "{\"id\": \"42\", \"title\": \"X\", \"current_version\": \"1\"}")
                .text("/resources/42/download", "<html><a href=\"https://evil/Cool.jar\">get</a></html>");
        SpigotMCProvider spigot = new SpigotMCProvider(http, settings(PlatformType.SPIGOTMC, ""), UA);
        ProviderException error = failure(spigot.download("42", null, "X-1.jar", dir, null));
        assertEquals(Reason.UNSUPPORTED, error.reason());
        assertTrue(error.getMessage().contains("https://www.spigotmc.org/resources/42/download"));
        assertTrue(http.uris().stream().noneMatch(u -> u.getHost().equals("evil")), "a link in a page is never followed");
    }
}
