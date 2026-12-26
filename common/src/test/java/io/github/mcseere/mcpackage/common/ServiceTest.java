package io.github.mcseere.mcpackage.common;

import io.github.mcengine.mclibs.common.disk.PluginFolder;
import io.github.mcseere.mcpackage.api.model.InstalledPackage;
import io.github.mcseere.mcpackage.api.model.PlatformType;
import io.github.mcseere.mcpackage.api.model.ProviderSettings;
import io.github.mcseere.mcpackage.common.ai.FileChoice;
import io.github.mcseere.mcpackage.common.ai.FileSelection;
import io.github.mcseere.mcpackage.common.ai.FileSelector;
import io.github.mcseere.mcpackage.common.descriptor.JarDescriptorReader;
import io.github.mcseere.mcpackage.common.provider.ProviderRegistry;
import io.github.mcseere.mcpackage.common.service.InstallReport;
import io.github.mcseere.mcpackage.common.service.InstallService;
import io.github.mcseere.mcpackage.common.service.NoteService;
import io.github.mcseere.mcpackage.common.service.SearchReport;
import io.github.mcseere.mcpackage.common.service.SearchService;
import io.github.mcseere.mcpackage.common.service.UpdateReport;
import io.github.mcseere.mcpackage.common.service.UpdateService;
import io.github.mcseere.mcpackage.common.state.VersionNotes;
import io.github.mcseere.mcpackage.common.state.PackageStates;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.lang.reflect.InvocationHandler;
import java.lang.reflect.Proxy;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ServiceTest {

    private static final Clock CLOCK = Clock.fixed(Instant.parse("2026-10-25T12:30:00Z"), ZoneOffset.UTC);

    private static ProviderRegistry modrinthOnly(FakeTransport http) {
        Map<PlatformType, ProviderSettings> settings = new EnumMap<>(PlatformType.class);
        settings.put(PlatformType.MODRINTH, ProviderSettings.defaults(PlatformType.MODRINTH));
        return ProviderRegistry.create(http, settings, "test");
    }

    private static FakeTransport modrinth(String version) {
        return new FakeTransport()
                .text("/project/econ/version", "[{\"id\": \"id-" + version + "\", \"version_number\": \"" + version
                        + "\", \"files\": [{\"filename\": \"econ-" + version + ".jar\", \"url\": \"https://cdn/econ.jar\", \"primary\": true}]}]")
                .text("/version/id-" + version, "{\"dependencies\": [{\"project_id\": \"\", \"file_name\": \"Vault\", \"dependency_type\": \"required\"}]}")
                .bytes("https://cdn/econ.jar", FakeTransport.jar("name: Econ"));
    }

    private static FakeTransport modrinthBuilds(String version) {
        return new FakeTransport()
                .text("/project/econ/version", "[{\"id\": \"id-" + version + "\", \"version_number\": \"" + version
                        + "\", \"files\": [{\"filename\": \"econ-spigot-" + version + ".jar\", \"url\": \"https://cdn/spigot.jar\", \"primary\": true},"
                        + " {\"filename\": \"econ-folia-" + version + ".jar\", \"url\": \"https://cdn/folia.jar\"},"
                        + " {\"filename\": \"econ-" + version + "-sources.zip\", \"url\": \"https://cdn/sources.zip\"}]}]")
                .text("/version/id-" + version, "{\"dependencies\": []}")
                .bytes("https://cdn/spigot.jar", FakeTransport.jar("name: Econ"))
                .bytes("https://cdn/folia.jar", FakeTransport.jar("name: Econ"));
    }

    /**
     * A selector that answers with a fixed file per call and remembers what it was asked.
     */
    private static final class ScriptedSelector implements FileSelector {

        final List<List<FileChoice>> asked = new ArrayList<>();

        private final java.util.function.Function<FileChoice, String> answer;

        ScriptedSelector(java.util.function.Function<FileChoice, String> answer) {
            this.answer = answer;
        }

        @Override
        public CompletableFuture<FileSelection> select(List<FileChoice> choices) {
            this.asked.add(choices);
            return CompletableFuture.completedFuture(new FileSelection(choices.stream().map(this.answer).toList(), ""));
        }
    }

    @Test
    void searchKeepsGoingWhenAPlatformFails() {
        FakeTransport http = new FakeTransport().answer("/search", 429, Map.of(), new byte[0]);
        SearchReport report = new SearchService(modrinthOnly(http))
                .search("econ", 5, List.of(PlatformType.MODRINTH, PlatformType.GITHUB)).join();
        assertTrue(report.hasFailures());
        assertEquals(2, report.errors().size());
        assertTrue(report.errors().get(PlatformType.GITHUB).contains("disabled"));
        assertTrue(report.errors().get(PlatformType.MODRINTH).contains("rate limit"));
    }

    @Test
    void installPlacesRecordsAndChecksDependencies(@TempDir Path root) {
        VersionNotes store = new VersionNotes(new PluginFolder(root.resolve("state")));
        InstallService install = new InstallService(modrinthOnly(modrinth("1.0")), store, root.resolve("plugins"),
                root.resolve("staging"), root.resolve("uninstall"), CLOCK, FileSelector.none("no AI"));
        InstallReport report = install.install(PlatformType.MODRINTH, "econ", null, null, true, name -> false).join();
        assertTrue(report.success(), report.message());
        assertTrue(Files.exists(root.resolve("plugins/Econ.jar")));
        assertEquals(List.of("Vault"), report.missing());
        assertEquals("1.0", store.find(PlatformType.MODRINTH, "econ").orElseThrow().version());

        InstallReport again = install.install(PlatformType.MODRINTH, "econ", null, "econ-1.0.jar", true, name -> true).join();
        assertFalse(again.success());
        assertTrue(again.skipped());
        assertFalse(again.hasFailures());
        assertTrue(again.message().contains("already installed"));
    }

    @Test
    void installSkipsAnInstalledProjectBeforeAnyRequest(@TempDir Path root) {
        VersionNotes store = new VersionNotes(new PluginFolder(root.resolve("state")));
        store.record(new InstalledPackage(PlatformType.MODRINTH, "econ", "id-1.0", "1.0", "econ-1.0.jar", "then"));
        FakeTransport http = modrinthBuilds("2.0");
        ScriptedSelector ai = new ScriptedSelector(choice -> choice.files().get(1));
        InstallService install = new InstallService(modrinthOnly(http), store, root.resolve("plugins"),
                root.resolve("staging"), root.resolve("uninstall"), CLOCK, ai);

        InstallReport report = install.install(PlatformType.MODRINTH, "econ", null, null, true, name -> true).join();

        assertTrue(report.skipped(), report.message());
        assertTrue(http.calls.isEmpty(), http.uris().toString());
        assertTrue(ai.asked.isEmpty());
    }

    @Test
    void installNeverTakesAPluginAnotherPlatformInstalled(@TempDir Path root) throws Exception {
        VersionNotes store = new VersionNotes(new PluginFolder(root.resolve("state")));
        Path plugins = Files.createDirectories(root.resolve("plugins"));
        Files.write(plugins.resolve("Econ.jar"), FakeTransport.jar("name: Econ\nversion: 0.9\n"));
        store.record(new InstalledPackage(PlatformType.GITHUB, "Owner/econ", "v0.9", "0.9", "Econ.jar", "then"));
        InstallService install = new InstallService(modrinthOnly(modrinth("1.0")), store, plugins,
                root.resolve("staging"), root.resolve("uninstall"), CLOCK, FileSelector.none("no AI"));

        InstallReport report = install.install(PlatformType.MODRINTH, "econ", null, null, true, name -> false).join();

        assertTrue(report.skipped(), report.message());
        assertFalse(report.hasFailures());
        assertTrue(report.message().contains("from GitHub (Owner/econ 0.9)"), report.message());
        assertTrue(store.find(PlatformType.MODRINTH, "econ").isEmpty());
        assertEquals("0.9", JarDescriptorReader.version(plugins.resolve("Econ.jar")).orElseThrow());
        try (var staged = Files.list(root.resolve("staging"))) {
            assertEquals(0, staged.count());
        }
    }

    @Test
    void installNeverTakesAPluginPutThereByHand(@TempDir Path root) throws Exception {
        Path plugins = Files.createDirectories(root.resolve("plugins"));
        Files.write(plugins.resolve("econ-old.jar"), FakeTransport.jar("name: ECON\n"));
        VersionNotes store = new VersionNotes(new PluginFolder(root.resolve("state")));
        InstallService install = new InstallService(modrinthOnly(modrinth("1.0")), store, plugins,
                root.resolve("staging"), root.resolve("uninstall"), CLOCK, FileSelector.none("no AI"));

        InstallReport report = install.install(PlatformType.MODRINTH, "econ", null, null, true, name -> false).join();

        assertTrue(report.skipped(), report.message());
        assertTrue(report.message().contains("by hand") && report.message().contains("econ-old.jar"), report.message());
        assertFalse(Files.exists(plugins.resolve("Econ.jar")));
    }

    @Test
    void installLetsTheAiChooseBetweenJars(@TempDir Path root) {
        VersionNotes store = new VersionNotes(new PluginFolder(root.resolve("state")));
        ScriptedSelector ai = new ScriptedSelector(choice -> "econ-folia-2.0.jar");
        InstallService install = new InstallService(modrinthOnly(modrinthBuilds("2.0")), store, root.resolve("plugins"),
                root.resolve("staging"), root.resolve("uninstall"), CLOCK, ai);

        InstallReport report = install.install(PlatformType.MODRINTH, "econ", null, null, true, name -> true).join();

        assertTrue(report.success(), report.message());
        assertTrue(Files.exists(root.resolve("plugins/Econ.jar")));
        assertEquals(1, ai.asked.size());
        // Only the jars are offered: the sources zip is never sent.
        assertEquals(List.of("econ-spigot-2.0.jar", "econ-folia-2.0.jar"), ai.asked.get(0).get(0).files());
        assertTrue(report.message().contains("chosen by the AI"), report.message());
    }

    @Test
    void installTakesTheFirstJarWhenTheAiCannotChoose(@TempDir Path root) {
        VersionNotes store = new VersionNotes(new PluginFolder(root.resolve("state")));
        InstallService install = new InstallService(modrinthOnly(modrinthBuilds("2.0")), store, root.resolve("plugins"),
                root.resolve("staging"), root.resolve("uninstall"), CLOCK, FileSelector.none("no key"));

        InstallReport report = install.install(PlatformType.MODRINTH, "econ", null, null, true, name -> true).join();

        assertTrue(report.success(), report.message());
        assertTrue(Files.exists(root.resolve("plugins/Econ.jar")));
        assertTrue(report.message().contains("no key"), report.message());
    }

    @Test
    void installAsksNoAiForASingleJar(@TempDir Path root) {
        ScriptedSelector ai = new ScriptedSelector(choice -> "");
        InstallService install = new InstallService(modrinthOnly(modrinth("1.0")), new VersionNotes(new PluginFolder(root.resolve("state"))),
                root.resolve("plugins"), root.resolve("staging"), root.resolve("uninstall"), CLOCK, ai);

        assertTrue(install.install(PlatformType.MODRINTH, "econ", null, null, true, name -> true).join().success());
        assertTrue(ai.asked.isEmpty());
    }

    @Test
    void installFetchesTheNamedFileOrSaysWhichExist(@TempDir Path root) {
        VersionNotes store = new VersionNotes(new PluginFolder(root.resolve("state")));
        InstallService install = new InstallService(modrinthOnly(modrinth("1.0")), store, root.resolve("plugins"),
                root.resolve("staging"), root.resolve("uninstall"), CLOCK, FileSelector.none("no AI"));
        InstallReport wrong = install.install(PlatformType.MODRINTH, "econ", "1.0", "missing.jar", false, name -> false).join();
        assertFalse(wrong.success());
        assertTrue(wrong.message().contains("econ-1.0.jar"), wrong.message());

        InstallReport named = install.install(PlatformType.MODRINTH, "econ", "1.0", "econ-1.0.jar", false, name -> false).join();
        assertTrue(named.success(), named.message());
        assertTrue(Files.exists(root.resolve("plugins/Econ.jar")));
        // Left for the record tool: nothing is written, and the report carries what to record.
        assertFalse(named.recorded());
        assertTrue(store.find(PlatformType.MODRINTH, "econ").isEmpty());
        assertEquals("Econ.jar", named.record().orElseThrow().fileName());
    }

    @Test
    void updateSyncsARecordWithAJarReplacedByHand(@TempDir Path root) throws Exception {
        VersionNotes store = new VersionNotes(new PluginFolder(root.resolve("state")));
        store.record(new InstalledPackage(PlatformType.MODRINTH, "econ", "id-1.0", "1.0", "Econ.jar", "then"));
        Path plugins = Files.createDirectories(root.resolve("plugins"));
        Files.write(plugins.resolve("Econ.jar"), FakeTransport.jar("name: Econ\nversion: 1.1\n"));
        UpdateService update = new UpdateService(modrinthOnly(modrinth("1.1")), store, plugins, root.resolve("update"),
                CLOCK, FileSelector.none("no AI"), notes(root), new FakeLatestVersions());

        UpdateReport report = update.update(false).join();

        assertEquals(1, report.count(UpdateReport.Status.UP_TO_DATE));
        assertTrue(report.entries().get(0).message().contains("not the recorded 1.0"), report.entries().get(0).message());
        assertEquals("1.1", store.find(PlatformType.MODRINTH, "econ").orElseThrow().version());
    }

    @Test
    void updateLeavesARecordWhoseUpdateIsStaged(@TempDir Path root) throws Exception {
        VersionNotes store = new VersionNotes(new PluginFolder(root.resolve("state")));
        store.record(new InstalledPackage(PlatformType.MODRINTH, "econ", "id-1.1", "1.1", "Econ.jar", "then"));
        Path plugins = Files.createDirectories(root.resolve("plugins"));
        Files.write(plugins.resolve("Econ.jar"), FakeTransport.jar("name: Econ\nversion: 1.0\n"));
        Files.write(Files.createDirectories(root.resolve("update")).resolve("Econ.jar"),
                FakeTransport.jar("name: Econ\nversion: 1.1\n"));
        UpdateService update = new UpdateService(modrinthOnly(modrinth("1.1")), store, plugins, root.resolve("update"),
                CLOCK, FileSelector.none("no AI"), notes(root), new FakeLatestVersions());

        update.update(false).join();

        assertEquals("1.1", store.find(PlatformType.MODRINTH, "econ").orElseThrow().version());
    }

    @Test
    void updateAsksTheAiOnceAndOnlyAboutOutdatedPackages(@TempDir Path root) throws Exception {
        plugin(root, "Econ-Folia.jar", "name: Econ\nversion: 1.0\n");
        plugin(root, "Chat.jar", "name: Chat\nversion: 2.0\n");
        VersionNotes store = new VersionNotes(new PluginFolder(root.resolve("state")));
        store.record(new InstalledPackage(PlatformType.MODRINTH, "econ", "id-1.0", "1.0", "Econ-Folia.jar", "x"));
        store.record(new InstalledPackage(PlatformType.MODRINTH, "chat", "chat-2.0", "2.0", "Chat.jar", "x"));
        FakeTransport http = modrinthBuilds("2.0")
                .text("/project/chat/version", "[{\"id\": \"chat-2.0\", \"version_number\": \"2.0\", \"files\": ["
                        + "{\"filename\": \"chat-spigot.jar\", \"url\": \"https://cdn/chat-spigot.jar\"},"
                        + " {\"filename\": \"chat-paper.jar\", \"url\": \"https://cdn/chat-paper.jar\"}]}]");
        ScriptedSelector ai = new ScriptedSelector(choice -> "econ-folia-2.0.jar");
        UpdateService update = new UpdateService(modrinthOnly(http), store, root.resolve("plugins"),
                root.resolve("update"), CLOCK, ai, notes(root), new FakeLatestVersions());

        UpdateReport check = update.update(false).join();
        assertEquals(1, check.count(UpdateReport.Status.AVAILABLE));
        assertTrue(ai.asked.isEmpty(), "a check never asks the AI");

        UpdateReport applied = update.update(true).join();
        assertEquals(1, applied.count(UpdateReport.Status.UPDATED));
        assertEquals(1, applied.count(UpdateReport.Status.UP_TO_DATE));
        assertEquals(1, ai.asked.size());
        List<FileChoice> asked = ai.asked.get(0);
        assertEquals(1, asked.size(), "the up-to-date package is not sent");
        assertEquals("Econ-Folia.jar", asked.get(0).installedFile());
        assertEquals(List.of("econ-spigot-2.0.jar", "econ-folia-2.0.jar"), asked.get(0).files());
        assertTrue(Files.exists(root.resolve("update/Econ.jar")));
        assertEquals("Econ.jar", store.find(PlatformType.MODRINTH, "econ").orElseThrow().fileName());
        UpdateReport.Entry econ = applied.entries().get(1);
        assertTrue(econ.message().contains("renamed from Econ-Folia.jar"), econ.message());
        assertTrue(http.uris().stream().anyMatch(u -> u.toString().equals("https://cdn/folia.jar")));
        assertTrue(http.uris().stream().noneMatch(u -> u.toString().equals("https://cdn/spigot.jar")));
        assertEquals("econ", econ.installed().projectId(), "entries keep the order of the notes");
    }

    @Test
    void updateStagesNewerJarsUnderTheInstalledName(@TempDir Path root) throws Exception {
        plugin(root, "Econ.jar", "name: Econ\nversion: 1.0\n");
        plugin(root, "X.jar", "name: X\nversion: 1\n");
        VersionNotes store = new VersionNotes(new PluginFolder(root.resolve("state")));
        store.record(new InstalledPackage(PlatformType.MODRINTH, "econ", "id-1.0", "1.0", "Econ.jar", "x"));
        store.record(new InstalledPackage(PlatformType.GITHUB, "acme/x", "v1", "v1", "X.jar", "x"));
        UpdateService update = new UpdateService(modrinthOnly(modrinth("1.1")), store, root.resolve("plugins"),
                root.resolve("update"), CLOCK, FileSelector.none("no AI"), notes(root), new FakeLatestVersions());

        UpdateReport check = update.update(false).join();
        assertEquals(1, check.count(UpdateReport.Status.AVAILABLE));
        assertEquals(1, check.count(UpdateReport.Status.SKIPPED));
        assertFalse(Files.exists(root.resolve("update/Econ.jar")));

        UpdateReport applied = update.update(true).join();
        assertEquals(1, applied.count(UpdateReport.Status.UPDATED));
        assertTrue(Files.exists(root.resolve("update/Econ.jar")));
        assertEquals("1.1", store.find(PlatformType.MODRINTH, "econ").orElseThrow().version());
        assertEquals(1, update.update(true).join().count(UpdateReport.Status.UP_TO_DATE));
    }

    /** The notes are complete in these tests, so nothing is asked. */
    private static NoteService notes(Path root) {
        return new NoteService(new VersionNotes(new PluginFolder(root.resolve("none"))), new FakeLatestVersions(),
                pages -> CompletableFuture.failedFuture(new IllegalStateException("no agent")), root.resolve("plugins"));
    }

    private static Path plugin(Path root, String fileName, String pluginYml) throws IOException {
        return Files.write(Files.createDirectories(root.resolve("plugins")).resolve(fileName), FakeTransport.jar(pluginYml));
    }

    private static PackageStates failingToRecord() {
        return (PackageStates) Proxy.newProxyInstance(PackageStates.class.getClassLoader(), new Class<?>[] {PackageStates.class},
                (proxy, method, args) -> {
                    if (method.getName().equals("record")) {
                        throw new IllegalStateException("server down");
                    }
                    return method.isDefault() ? InvocationHandler.invokeDefault(proxy, method, args) : List.of();
                });
    }

    private static UpdateReport.Entry updated(Path root, PackageStates store, FakeTransport http) {
        return new UpdateService(modrinthOnly(http), store, root.resolve("plugins"), root.resolve("update"), CLOCK,
                FileSelector.none("no AI"), notes(root), new FakeLatestVersions()).update(true).join().entries().get(0);
    }

    @Test
    void installTellsWhenAJarHasNoChecksum(@TempDir Path root) {
        InstallReport report = new InstallService(modrinthOnly(modrinth("1.0")), new VersionNotes(new PluginFolder(root.resolve("state"))),
                root.resolve("plugins"), root.resolve("staging"), root.resolve("uninstall"), CLOCK, FileSelector.none("no AI"))
                .install(PlatformType.MODRINTH, "econ", null, null, true, name -> true).join();
        assertTrue(report.message().contains("NOT VERIFIED"), report.message());
    }

    @Test
    void installTakesTheJarBackWhenItCannotBeRecorded(@TempDir Path root) throws Exception {
        PackageStates store = failingToRecord();
        InstallReport report = new InstallService(modrinthOnly(modrinth("1.0")), store, root.resolve("plugins"),
                root.resolve("staging"), root.resolve("uninstall"), CLOCK, FileSelector.none("no AI"))
                .install(PlatformType.MODRINTH, "econ", null, null, true, name -> true).join();
        assertTrue(report.hasFailures());
        assertFalse(Files.exists(root.resolve("plugins/Econ.jar")), "a failed install leaves nothing that loads");
    }

    @Test
    void installClearsAnOldUninstallMarkerOfThatName(@TempDir Path root) throws Exception {
        Path marker = Files.writeString(Files.createDirectories(root.resolve("uninstall")).resolve("Econ.jar"), "Econ.jar");
        InstallReport report = new InstallService(modrinthOnly(modrinth("1.0")), new VersionNotes(new PluginFolder(root.resolve("state"))),
                root.resolve("plugins"), root.resolve("staging"), root.resolve("uninstall"), CLOCK, FileSelector.none("no AI"))
                .install(PlatformType.MODRINTH, "econ", null, null, true, name -> true).join();
        assertTrue(report.success(), report.message());
        assertFalse(Files.exists(marker));
    }

    @Test
    void updateNeverBringsAJarOnlyARecordNames(@TempDir Path root) {
        VersionNotes store = new VersionNotes(new PluginFolder(root.resolve("state")));
        store.record(new InstalledPackage(PlatformType.MODRINTH, "econ", "id-1.0", "1.0", "Econ.jar", "x"));
        FakeTransport http = modrinth("1.1");
        assertEquals(UpdateReport.Status.SKIPPED, updated(root, store, http).status());
        assertTrue(http.calls.isEmpty(), http.uris().toString());
    }

    @Test
    void updateRefusesAJarOfAnotherPlugin(@TempDir Path root) throws Exception {
        plugin(root, "X.jar", "name: X\nversion: 1.0\n");
        Files.write(Files.createDirectories(root.resolve("update")).resolve("Econ.jar"), FakeTransport.jar("name: Econ\nversion: 7\n"));
        VersionNotes store = new VersionNotes(new PluginFolder(root.resolve("state")));
        store.record(new InstalledPackage(PlatformType.MODRINTH, "econ", "id-1.0", "1.0", "X.jar", "x"));

        UpdateReport.Entry entry = updated(root, store, modrinth("1.1"));

        assertEquals(UpdateReport.Status.FAILED, entry.status());
        assertTrue(entry.message().contains("Econ instead of X"), entry.message());
        assertEquals("7", JarDescriptorReader.version(root.resolve("update/Econ.jar")).orElseThrow(),
                "the update staged for the other plugin stays");
        assertEquals("X.jar", store.find(PlatformType.MODRINTH, "econ").orElseThrow().fileName());
    }

    @Test
    void updateDoesNotRepeatForAJarThatOnlyAddsAWord(@TempDir Path root) throws Exception {
        plugin(root, "Econ.jar", "name: Econ\nversion: 1.1-SNAPSHOT\n");
        VersionNotes store = new VersionNotes(new PluginFolder(root.resolve("state")));
        store.record(new InstalledPackage(PlatformType.MODRINTH, "econ", "id-1.1", "1.1", "Econ.jar", "x"));
        assertEquals(UpdateReport.Status.UP_TO_DATE, updated(root, store, modrinth("1.1")).status());
        assertEquals("1.1", store.find(PlatformType.MODRINTH, "econ").orElseThrow().version());
    }

    @Test
    void updateNeverGoesBackBehindAJarPutThereByHand(@TempDir Path root) throws Exception {
        plugin(root, "Econ.jar", "name: Econ\nversion: 1.3\n");
        VersionNotes store = new VersionNotes(new PluginFolder(root.resolve("state")));
        store.record(new InstalledPackage(PlatformType.MODRINTH, "econ", "id-1.2", "release-1.2", "Econ.jar", "x"));
        assertEquals(UpdateReport.Status.UP_TO_DATE, updated(root, store, modrinth("release-1.2")).status());
        assertEquals(UpdateReport.Status.UPDATED, updated(root, store, modrinth("release-1.4")).status());
    }

    /** Fails the call when the records are read on the thread that started the run, which is the game thread. */
    private static PackageStates refusing(Thread caller) {
        return (PackageStates) Proxy.newProxyInstance(PackageStates.class.getClassLoader(), new Class<?>[] {PackageStates.class},
                (proxy, method, args) -> {
                    if (Thread.currentThread() == caller) {
                        throw new IllegalStateException("read on the calling thread");
                    }
                    if (method.isDefault()) {
                        return InvocationHandler.invokeDefault(proxy, method, args);
                    }
                    return List.class.equals(method.getReturnType()) ? List.of() : null;
                });
    }

    @Test
    void readsTheRecordsAwayFromTheCallingThread(@TempDir Path root) {
        PackageStates store = refusing(Thread.currentThread());
        UpdateReport update = new UpdateService(modrinthOnly(modrinth("1.0")), store, root.resolve("plugins"),
                root.resolve("update"), CLOCK, FileSelector.none("no AI"), notes(root), new FakeLatestVersions()).update(true).join();
        assertFalse(update.hasFailures(), update.summary());

        InstallReport install = new InstallService(modrinthOnly(modrinth("1.0")), store, root.resolve("plugins"),
                root.resolve("staging"), root.resolve("uninstall"), CLOCK, FileSelector.none("no AI"))
                .install(PlatformType.MODRINTH, "econ", null, null, true, name -> false).join();
        assertTrue(install.success(), install.message());
    }
}
