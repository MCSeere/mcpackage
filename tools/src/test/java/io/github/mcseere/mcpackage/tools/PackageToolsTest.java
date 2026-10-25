package io.github.mcseere.mcpackage.tools;

import io.github.mcseere.mcpackage.api.IPlatformProvider;
import io.github.mcseere.mcpackage.api.Permissions;
import io.github.mcseere.mcpackage.api.ProviderException;
import io.github.mcseere.mcpackage.api.ProviderException.Reason;
import io.github.mcseere.mcpackage.api.model.DependencyKind;
import io.github.mcseere.mcpackage.api.model.DownloadResult;
import io.github.mcseere.mcpackage.api.model.InstalledPackage;
import io.github.mcseere.mcpackage.api.model.PackageDependency;
import io.github.mcseere.mcpackage.api.model.PackageFile;
import io.github.mcseere.mcpackage.api.model.PackageInfo;
import io.github.mcseere.mcpackage.api.model.PackageVersion;
import io.github.mcseere.mcpackage.api.model.PlatformType;
import io.github.mcseere.mcpackage.common.report.RunReport;
import io.github.mcseere.mcpackage.common.service.InstallReport;
import org.junit.jupiter.api.Test;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class PackageToolsTest {

    private static final ToolCaller SERVER = new ToolCaller("server", "console");
    private static final UUID PLAYER = UUID.fromString("00000000-0000-0000-0000-000000000001");

    /** A provider answering from fixed data, failing every call for project "limited". */
    private static final class FixedProvider implements IPlatformProvider {
        private final PlatformType platform;

        FixedProvider(PlatformType platform) {
            this.platform = platform;
        }

        @Override
        public PlatformType platform() {
            return this.platform;
        }

        @Override
        public CompletableFuture<List<PackageInfo>> search(String query, int limit) {
            return CompletableFuture.completedFuture(List.of(
                    new PackageInfo(this.platform, "acme/econ", "Econ", "acme", "Money\nplugin", "", 42)));
        }

        @Override
        public CompletableFuture<PackageVersion> latestVersion(String projectId) {
            if ("limited".equals(projectId)) {
                return CompletableFuture.failedFuture(new ProviderException(Reason.RATE_LIMITED, "Rate limit reached."));
            }
            return CompletableFuture.completedFuture(new PackageVersion(this.platform, projectId, "2.0", "2.0", "2026-01-01",
                    List.of(new PackageFile("Econ-2.0.jar", "u", 10), new PackageFile("Econ-2.0-sources.zip", "s", -1))));
        }

        @Override
        public CompletableFuture<PackageVersion> version(String projectId, String version) {
            return latestVersion(projectId);
        }

        @Override
        public CompletableFuture<List<PackageDependency>> dependencies(String projectId, String version) {
            return CompletableFuture.completedFuture(List.of(new PackageDependency("Vault", "", DependencyKind.REQUIRED),
                    new PackageDependency("LuckPerms", "", DependencyKind.OPTIONAL)));
        }

        @Override
        public CompletableFuture<DownloadResult> download(String projectId, String version, String targetFile, Path directory,
                                                          String fileName) {
            throw new UnsupportedOperationException("tools install through the port");
        }
    }

    /** A port granting the server everything and the test player only what is listed. */
    private static final class FakePort implements PackageToolPort {
        final Set<String> granted = new HashSet<>();
        final List<String> installs = new ArrayList<>();
        final List<InstalledPackage> records = new ArrayList<>();
        final List<RunReport> logged = new ArrayList<>();

        @Override
        public Optional<IPlatformProvider> provider(PlatformType platform) {
            return platform == PlatformType.GITLAB ? Optional.empty() : Optional.of(new FixedProvider(platform));
        }

        @Override
        public CompletableFuture<Boolean> isAllowed(ToolCaller caller, String permission) {
            return CompletableFuture.completedFuture(caller.isServer()
                    || (caller.playerUuid().filter(PLAYER::equals).isPresent() && this.granted.contains(permission)));
        }

        @Override
        public Optional<InstalledPackage> installed(PlatformType platform, String projectId) {
            return Optional.of(new InstalledPackage(platform, projectId, "1.0", "1.0", "Econ.jar", ""));
        }

        @Override
        public boolean isPluginInstalled(String pluginName) {
            return "LuckPerms".equalsIgnoreCase(pluginName);
        }

        @Override
        public CompletableFuture<InstallReport> install(PlatformType platform, String projectId, String version, String targetFile) {
            this.installs.add(platform.id() + ":" + projectId + ":" + version + ":" + targetFile);
            return CompletableFuture.completedFuture(new InstallReport(platform, projectId, true, "installed 2.0 as Econ-2.0.jar.",
                    List.of(), List.of(), "", new InstalledPackage(platform, projectId, "2.0", "2.0", targetFile, "now"), false));
        }

        @Override
        public void recordPackage(InstalledPackage record) {
            if ("Missing.jar".equals(record.fileName())) {
                throw new ProviderException(Reason.NOT_FOUND, "There is no Missing.jar in the plugins folder; download it first.");
            }
            this.records.removeIf(r -> r.platform() == record.platform() && r.projectId().equalsIgnoreCase(record.projectId()));
            this.records.add(record);
        }

        @Override
        public void log(ToolCaller caller, RunReport report) {
            this.logged.add(report);
        }
    }

    private static PluginTool tool(List<PluginTool> tools, String name) {
        return tools.stream().filter(t -> t.getName().equals(name)).findFirst().orElseThrow();
    }

    @Test
    void registersTwentyFiveDistinctToolsWithValidSchemas() {
        List<PluginTool> tools = PackageTools.all(new FakePort());
        assertEquals(25, tools.size());
        assertEquals(25, tools.stream().map(PluginTool::getName).distinct().count());
        for (PluginTool t : tools) {
            assertTrue(t.getName().matches("mcpackage_(github|gitlab|modrinth|hangar|spigotmc)_(discovery|check_version|dependency|download|record)"), t.getName());
            String platform = t.getName().split("_")[1];
            assertTrue(t.getClass().getPackageName().endsWith(".tools." + platform), t.getClass().getName());
            assertEquals(List.of(PackageTools.CATEGORY_ID), t.getCategories());
            assertTrue(t.getParametersJsonSchema().startsWith("{\"type\": \"object\""));
            assertTrue(t.getClass().getSimpleName().endsWith("Tool"));
            assertEquals(t.getName().endsWith("_download"), t.getParametersJsonSchema().contains("\"required\": [\"project\", \"target_file\"]"));
        }
    }

    @Test
    void checksPermissionsForPlayersAndRefusesUnknownCallers() {
        FakePort port = new FakePort();
        PluginTool discovery = tool(PackageTools.all(port), "mcpackage_modrinth_discovery");
        ToolCaller player = new ToolCaller("player", PLAYER.toString());
        Map<String, Object> args = Map.of("query", "econ");

        assertTrue(discovery.execute(args, player).join().contains(Permissions.SEARCH));
        assertTrue(discovery.execute(args, new ToolCaller("guild", "x")).join().startsWith("Error:"));
        assertTrue(discovery.execute(args, null).join().startsWith("Error:"));

        port.granted.add(Permissions.SEARCH);
        String answer = discovery.execute(args, player).join();
        assertTrue(answer.contains("acme/econ — Econ by acme: Money plugin (42)"), answer);
    }

    @Test
    void reportsVersionsAndDependenciesAgainstTheServer() {
        List<PluginTool> tools = PackageTools.all(new FakePort());
        String version = tool(tools, "mcpackage_hangar_check_version").execute(Map.of("project", "acme/econ"), SERVER).join();
        assertTrue(version.contains("version 2.0") && version.contains("an update is available"), version);
        assertTrue(version.contains("\n- Econ-2.0.jar (10 bytes)\n- Econ-2.0-sources.zip — not a jar\n"), version);

        String deps = tool(tools, "mcpackage_spigotmc_dependency").execute(Map.of("project", "42"), SERVER).join();
        assertTrue(deps.contains("Vault (required) — not installed"), deps);
        assertTrue(deps.contains("LuckPerms (optional) — installed"), deps);
        assertTrue(deps.contains("1 required dependency(ies)"), deps);
    }

    @Test
    void degradesToErrorAnswers() {
        List<PluginTool> tools = PackageTools.all(new FakePort());
        assertTrue(tool(tools, "mcpackage_github_check_version").execute(Map.of("project", "limited"), SERVER).join()
                .equals("Error: Rate limit reached."));
        assertTrue(tool(tools, "mcpackage_github_check_version").execute(Map.of(), SERVER).join()
                .contains("'project' argument is required"));
        assertTrue(tool(tools, "mcpackage_gitlab_discovery").execute(Map.of("query", "x"), SERVER).join()
                .contains("GitLab is disabled"));
    }

    @Test
    void downloadsInstallThroughThePortAndLog() {
        FakePort port = new FakePort();
        String answer = tool(PackageTools.all(port), "mcpackage_modrinth_download")
                .execute(Map.of("project", "econ", "version", "2.0", "target_file", "Econ-2.0.jar"), SERVER).join();
        assertEquals(List.of("modrinth:econ:2.0:Econ-2.0.jar"), port.installs);
        assertEquals(1, port.logged.size());
        assertTrue(answer.startsWith("Modrinth econ: installed 2.0"), answer);
        assertTrue(answer.endsWith("call mcpackage_modrinth_record with project=econ, version=2.0, file_name=Econ-2.0.jar."), answer);
        assertTrue(port.records.isEmpty(), "the download tool must not record");

        String missing = tool(PackageTools.all(port), "mcpackage_modrinth_download")
                .execute(Map.of("project", "econ"), SERVER).join();
        assertTrue(missing.contains("'target_file' argument is required"), missing);
        assertEquals(1, port.installs.size());
    }

    @Test
    void recordToolsWriteOneRecordPerProject() {
        FakePort port = new FakePort();
        PluginTool record = tool(PackageTools.all(port), "mcpackage_github_record");
        assertTrue(record.getParametersJsonSchema().contains("\"required\": [\"project\", \"version\", \"file_name\"]"));
        ToolCaller player = new ToolCaller("player", PLAYER.toString());
        Map<String, Object> args = Map.of("project", "acme/econ", "version", "v2", "file_name", "Econ-2.jar");
        assertTrue(record.execute(args, player).join().contains(Permissions.INSTALL));
        assertTrue(port.records.isEmpty());

        String answer = record.execute(args, SERVER).join();
        assertEquals("GitHub acme/econ: recorded v2 as Econ-2.jar in github.json; /package update now keeps it current.", answer);
        record.execute(Map.of("project", "acme/econ", "version", "v3", "file_name", "Econ-3.jar"), SERVER).join();
        assertEquals(1, port.records.size());
        assertEquals("v3", port.records.get(0).version());
        assertEquals(2, port.logged.size());

        assertTrue(record.execute(Map.of("project", "acme/econ", "version", "v3", "file_name", "../evil.jar"), SERVER).join()
                .contains("plain .jar file name"));
        assertTrue(record.execute(Map.of("project", "acme/econ", "version", "v3"), SERVER).join()
                .contains("'file_name' argument is required"));
        assertTrue(record.execute(Map.of("project", "acme/econ", "version", "v3", "file_name", "Missing.jar"), SERVER).join()
                .startsWith("Error: There is no Missing.jar"));
    }

    @Test
    void adapterPresentsToolsAsTheForeignInterface() {
        PluginTool discovery = tool(PackageTools.all(new FakePort()), "mcpackage_github_discovery");
        FakeAITool proxy = (FakeAITool) MCAgentsToolAdapter.create(FakeAITool.class, discovery);
        assertEquals(discovery.getName(), proxy.getName());
        assertEquals(discovery.getParametersJsonSchema(), proxy.getParametersJsonSchema());
        String answer = proxy.execute(Map.of("query", "econ"), new FakeAITool.FakeAccount("server", "console", "secret")).join();
        assertTrue(answer.startsWith("Found 1 GitHub project(s)"), answer);
    }
}
