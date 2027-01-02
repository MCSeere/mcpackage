package io.github.mcseere.mcpackage.tools;

import io.github.mcengine.mclibs.api.agent.AgentTool;
import io.github.mcengine.mclibs.api.agent.ToolCaller;
import io.github.mcengine.mclibs.common.disk.PluginFolder;
import io.github.mcengine.mclibs.common.log.PluginLog;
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
import io.github.mcseere.mcpackage.common.MCPackageProvider;
import io.github.mcseere.mcpackage.common.provider.ProviderRegistry;
import io.github.mcseere.mcpackage.common.service.InstallService;
import io.github.mcseere.mcpackage.common.service.PackageLog;
import io.github.mcseere.mcpackage.common.service.PackageServices;
import io.github.mcseere.mcpackage.common.service.PlatformQueries;
import io.github.mcseere.mcpackage.common.service.RecordService;
import io.github.mcseere.mcpackage.common.service.SearchService;
import io.github.mcseere.mcpackage.common.service.NoteService;
import io.github.mcseere.mcpackage.common.state.LatestVersion;
import io.github.mcseere.mcpackage.common.state.LatestVersions;
import io.github.mcseere.mcpackage.common.state.PackageStates;
import io.github.mcseere.mcpackage.common.state.VersionNotes;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Clock;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.stream.Collectors;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class PackageToolsTest {

    private static final ToolCaller SERVER = new ToolCaller("server", "console");
    private static final UUID PLAYER = UUID.fromString("00000000-0000-0000-0000-000000000001");

    /** A provider answering from fixed data, failing every call for project "limited". */
    private static final class FixedProvider implements IPlatformProvider {
        private final PlatformType platform;

        private final List<String> installs;

        FixedProvider(PlatformType platform, List<String> installs) {
            this.installs = installs;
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
                    List.of(new PackageFile("Econ-2.0.jar", "u", 10, ""), new PackageFile("Econ-2.0-sources.zip", "s", -1, ""))));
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
            this.installs.add(this.platform.id() + ":" + projectId + ":" + version + ":" + targetFile);
            try {
                Files.createDirectories(directory);
                Path jar = Files.createFile(directory.resolve(targetFile));
                return CompletableFuture.completedFuture(
                        new DownloadResult(this.platform, projectId, "2.0", "2.0", jar, 0, "", true));
            } catch (IOException e) {
                throw new UncheckedIOException(e);
            }
        }
    }

    /** A port granting the server everything and the test player only what is listed. */
    private static final class FakePort implements PackageToolPort {
        final Set<String> granted = new HashSet<>();

        @Override
        public CompletableFuture<Boolean> isAllowed(ToolCaller caller, String permission) {
            return CompletableFuture.completedFuture(caller.isServer()
                    || (caller.playerUuid().filter(PLAYER::equals).isPresent() && this.granted.contains(permission)));
        }

        @Override
        public boolean isPluginInstalled(String pluginName) {
            return "LuckPerms".equalsIgnoreCase(pluginName);
        }
    }

    /** Records in memory that remember which threads wrote them. */
    private static final class FakeStore implements PackageStates {
        final List<InstalledPackage> records = new ArrayList<>();
        final Set<Thread> recordingThreads = new HashSet<>();

        @Override
        public List<InstalledPackage> load(PlatformType platform) {
            return this.records.stream().filter(r -> r.platform() == platform).toList();
        }

        @Override
        public List<InstalledPackage> all() {
            return List.copyOf(this.records);
        }

        @Override
        public void record(InstalledPackage record) {
            this.recordingThreads.add(Thread.currentThread());
            remove(record.platform(), record.projectId());
            this.records.add(record);
        }

        @Override
        public void remove(PlatformType platform, String projectId) {
            this.records.removeIf(r -> r.platform() == platform && r.projectId().equalsIgnoreCase(projectId));
        }
    }

    private static final LatestVersions NO_VERSIONS = new LatestVersions() {
        @Override
        public Map<String, LatestVersion> all() {
            return Map.of();
        }

        @Override
        public void save(LatestVersion latest) {
            throw new AssertionError("only an update finds the newest version");
        }
    };

    @TempDir
    Path folder;

    private final FakeStore store = new FakeStore();
    private final List<String> installs = new ArrayList<>();

    /** MCPackage's API with every platform but GitLab, answering from fixed data. */
    private List<AgentTool> tools(PackageToolPort port) {
        ProviderRegistry registry = new ProviderRegistry(Stream.of(PlatformType.values())
                .filter(p -> p != PlatformType.GITLAB)
                .collect(Collectors.toMap(p -> p, p -> new FixedProvider(p, this.installs))));
        Path plugins = this.folder.resolve("plugins");
        PackageServices services = new PackageServices(new PlatformQueries(registry), new SearchService(registry),
                new InstallService(registry, this.store, plugins, this.folder.resolve("downloads"), this.folder.resolve("uninstall"), Clock.systemUTC(), null),
                null, null, new RecordService(this.store, plugins), new NoteService(new VersionNotes(new PluginFolder(this.folder)),
                        NO_VERSIONS, pages -> null, plugins), new PackageLog(PluginLog.to(entry -> { })));
        return PackageTools.all(new MCPackageProvider(() -> services, port::isPluginInstalled), port);
    }

    private static AgentTool tool(List<AgentTool> tools, String name) {
        return tools.stream().filter(t -> t.getName().equals(name)).findFirst().orElseThrow();
    }

    @Test
    void registersDistinctToolsWithValidSchemas() {
        List<AgentTool> tools = tools(new FakePort());
        assertEquals(30, tools.size());
        assertEquals(30, tools.stream().map(AgentTool::getName).distinct().count());
        for (AgentTool t : tools) {
            if (t.getName().matches("mcpackage_(save_versions|list_installed|uninstall|check_updates|update)")) {
                assertEquals(t.getName().matches("mcpackage_(uninstall|update)"), t.needsConfirmation(), t.getName());
                continue;
            }
            assertTrue(t.getName().matches("mcpackage_(github|gitlab|modrinth|hangar|spigotmc)_(discovery|check_version|dependency|download|record)"), t.getName());
            assertEquals(List.of(PackageTools.CATEGORY_ID), t.getCategories());
            assertTrue(t.getParametersJsonSchema().startsWith("{\"type\": \"object\""));
            assertEquals(t.getName().matches(".*_(download|record)"), t.needsConfirmation(), t.getName());
            assertEquals(t.getName().endsWith("_download"), t.getParametersJsonSchema().contains("\"required\": [\"project\", \"target_file\"]"));
        }
    }

    @Test
    void checksPermissionsForPlayersAndRefusesUnknownCallers() {
        FakePort port = new FakePort();
        AgentTool discovery = tool(tools(port), "mcpackage_modrinth_discovery");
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
        this.store.record(new InstalledPackage(PlatformType.HANGAR, "acme/econ", "1.0", "1.0", "Econ.jar", ""));
        List<AgentTool> tools = tools(new FakePort());
        String version = tool(tools, "mcpackage_hangar_check_version").execute(Map.of("project", "acme/econ"), SERVER).join();
        assertTrue(version.contains("version 2.0") && version.contains("an update is available"), version);
        assertTrue(version.contains("\n- Econ-2.0.jar (10 bytes)\n- Econ-2.0-sources.zip — not a jar\n"), version);

        String deps = tool(tools, "mcpackage_spigotmc_dependency").execute(Map.of("project", "42"), SERVER).join();
        assertTrue(deps.contains("Vault (required) — not installed"), deps);
        assertTrue(deps.contains("LuckPerms (optional) — installed"), deps);
        assertTrue(deps.contains("1 required dependency(ies)"), deps);
    }

    @Test
    void listsWhatIsRecorded() {
        this.store.record(new InstalledPackage(PlatformType.HANGAR, "acme/econ", "1.0", "1.0", "Econ.jar", ""));
        assertEquals("hangar acme/econ 1.0 (Econ.jar)",
                tool(tools(new FakePort()), "mcpackage_list_installed").execute(Map.of(), SERVER).join());
    }

    @Test
    void degradesToErrorAnswers() {
        List<AgentTool> tools = tools(new FakePort());
        assertTrue(tool(tools, "mcpackage_github_check_version").execute(Map.of("project", "limited"), SERVER).join()
                .equals("Error: Rate limit reached."));
        assertTrue(tool(tools, "mcpackage_github_check_version").execute(Map.of(), SERVER).join()
                .contains("'project' argument is required"));
        assertTrue(tool(tools, "mcpackage_gitlab_discovery").execute(Map.of("query", "x"), SERVER).join()
                .contains("GitLab is disabled"));
    }

    @Test
    void downloadsInstallThroughThePort() {
        FakePort port = new FakePort();
        String answer = tool(tools(port), "mcpackage_modrinth_download")
                .execute(Map.of("project", "econ", "version", "2.0", "target_file", "Econ-2.0.jar"), SERVER).join();
        assertEquals(List.of("modrinth:econ:2.0:Econ-2.0.jar"), this.installs);
        assertTrue(answer.startsWith("Modrinth econ: installed 2.0"), answer);
        assertTrue(answer.endsWith("call mcpackage_modrinth_record with project=econ, version=2.0, file_name=Econ-2.0.jar."), answer);
        assertTrue(this.store.records.isEmpty(), "the download tool must not record");

        String missing = tool(tools(port), "mcpackage_modrinth_download")
                .execute(Map.of("project", "econ"), SERVER).join();
        assertTrue(missing.contains("'target_file' argument is required"), missing);
        assertEquals(1, this.installs.size());
    }

    @Test
    void recordToolsWriteOneRecordPerProject() throws IOException {
        Path plugins = Files.createDirectories(this.folder.resolve("plugins"));
        Files.createFile(plugins.resolve("Econ-2.jar"));
        Files.createFile(plugins.resolve("Econ-3.jar"));
        FakePort port = new FakePort();
        AgentTool record = tool(tools(port), "mcpackage_github_record");
        assertTrue(record.getParametersJsonSchema().contains("\"required\": [\"project\", \"version\", \"file_name\"]"));
        ToolCaller player = new ToolCaller("player", PLAYER.toString());
        Map<String, Object> args = Map.of("project", "acme/econ", "version", "v2", "file_name", "Econ-2.jar");
        assertTrue(record.execute(args, player).join().contains(Permissions.INSTALL));
        assertTrue(this.store.records.isEmpty());

        String answer = record.execute(args, SERVER).join();
        assertEquals("GitHub acme/econ: recorded v2 as Econ-2.jar; /package update now keeps it current.", answer);
        record.execute(Map.of("project", "acme/econ", "version", "v3", "file_name", "Econ-3.jar"), SERVER).join();
        assertFalse(this.store.recordingThreads.contains(Thread.currentThread()), "a tool never writes on the calling thread");
        assertEquals(1, this.store.records.size());
        assertEquals("v3", this.store.records.get(0).version());

        assertTrue(record.execute(Map.of("project", "acme/econ", "version", "v3", "file_name", "../evil.jar"), SERVER).join()
                .contains("plain .jar file name"));
        assertTrue(record.execute(Map.of("project", "acme/econ", "version", "v3"), SERVER).join()
                .contains("'file_name' argument is required"));
        assertTrue(record.execute(Map.of("project", "acme/econ", "version", "v3", "file_name", "Missing.jar"), SERVER).join()
                .startsWith("Error: There is no Missing.jar"));
    }

    @Test
    void savesTheVersionsAPersonNamesInOneFileEach() throws IOException {
        FakePort port = new FakePort();
        AgentTool save = tool(tools(port), "mcpackage_save_versions");
        Map<String, Object> args = Map.of("plugins", List.of(Map.of("name", "Econ", "version", "1.0"),
                Map.of("name", "Chat", "version", "2.0", "platform", "github", "project", "acme/chat")));
        assertTrue(save.execute(args, new ToolCaller("player", PLAYER.toString())).join().contains(Permissions.UPDATE));

        String answer = save.execute(args, SERVER).join();
        assertTrue(answer.startsWith("Saved the versions of 2 plugin(s). Not known where these come from: Econ."), answer);
        assertTrue(Files.readString(this.folder.resolve("installed/Chat.md")).contains("- Project: acme/chat"));
        assertTrue(Files.exists(this.folder.resolve("installed/Econ.md")));
        assertTrue(save.execute(Map.of("plugins", List.of(Map.of("name", "Econ"))), SERVER).join().startsWith("Error:"));
        assertTrue(save.execute(Map.of("plugins", List.of(Map.of("name", "../../evil", "version", "1"))), SERVER).join().startsWith("Saved"));
        assertFalse(Files.exists(this.folder.resolve("../evil.md")));
        assertTrue(save.execute(Map.of(), SERVER).join().startsWith("Error:"));
    }
}
