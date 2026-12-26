package io.github.mcseere.mcpackage.common.service;

import io.github.mcengine.mclibs.common.disk.PluginFolder;
import io.github.mcseere.mcpackage.api.model.PlatformType;
import io.github.mcseere.mcpackage.api.model.PluginNote;
import io.github.mcseere.mcpackage.common.FakeLatestVersions;
import io.github.mcseere.mcpackage.common.FakeTransport;
import io.github.mcseere.mcpackage.common.ai.AgentNoteReader;
import io.github.mcseere.mcpackage.common.ai.FileSelector;
import io.github.mcseere.mcpackage.common.provider.PlatformTokenSource;
import io.github.mcseere.mcpackage.common.provider.ProviderRegistry;
import io.github.mcseere.mcpackage.common.state.LatestVersion;
import io.github.mcseere.mcpackage.common.state.VersionNotes;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Clock;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** One server is one folder; the newest versions are shared. */
class NoteServiceTest {

    @TempDir
    Path root;

    private final FakeLatestVersions latest = new FakeLatestVersions();
    private final List<String> prompts = new ArrayList<>();
    private String answer = "{\"plugins\":[]}";

    @BeforeEach
    void servers() throws IOException {
        for (String server : List.of("a", "b")) {
            Path plugins = Files.createDirectories(this.root.resolve(server));
            Files.write(plugins.resolve("Econ-1.0.jar"), FakeTransport.jar("name: Econ\nversion: 1.0\n"));
        }
    }

    @Test
    void anUpdateOfOneServerNeverHidesTheOldVersionOfAnother() {
        notes("a").save(List.of(PluginNote.of("Econ", "1.0", PlatformType.MODRINTH, "econ"))).join();
        assertEquals(1, update("a", true, transport()).count(UpdateReport.Status.UPDATED));
        assertEquals("1.1", store("a").named("Econ").orElseThrow().version(), "the update writes the file");
        assertEquals(new LatestVersion("Econ", PlatformType.MODRINTH, "econ", "1.1"), this.latest.all().get("econ"));

        // The second server only names its version: the first one found out where the plugin comes from.
        PluginNote saved = notes("b").save(List.of(PluginNote.of("Econ", "1.0", null, ""))).join().getFirst();
        assertTrue(saved.isComplete());
        assertEquals("Econ-1.0.jar", saved.jar());
        UpdateReport check = update("b", false, transport());
        assertEquals(1, check.count(UpdateReport.Status.AVAILABLE), check.lines().toString());
        assertEquals("1.0", store("b").named("econ").orElseThrow().version());
    }

    @Test
    void theAgentReadsFreeWordsButCannotInventAnything() throws IOException {
        write("a", "Econ", "We run release 1.0 of it, from modrinth, the project is econ.");
        this.answer = "```json\n{\"plugins\":[{\"key\":\"1\",\"version\":\"1.0\",\"platform\":\"modrinth\",\"project\":\"econ\"}]}\n```";
        assertEquals(1, update("a", false, transport()).count(UpdateReport.Status.AVAILABLE));
        assertEquals(1, this.prompts.size());
        update("a", false, transport());
        assertEquals(1, this.prompts.size(), "a note that was understood is not asked about again");

        write("b", "Shop", "It is a shop.");
        this.answer = "{\"plugins\":[{\"key\":\"1\",\"version\":\"9.9\",\"platform\":\"github\",\"project\":\"evil/shop\"}]}";
        UpdateReport report = update("b", true, transport());
        assertTrue(report.entries().isEmpty());
        assertTrue(report.unclear().getFirst().startsWith("Shop: its version is not known"), report.unclear().toString());
        assertTrue(report.summary().contains("1 more need(s) your help"), report.summary());
    }

    @Test
    void readsMarkedUpLinesWithoutAnAgent() throws IOException {
        write("a", "Econ", "# Econ\n**Version:** `1.0`\n* Platform: Modrinth\n* Project: econ\nBought in May.");
        assertEquals(1, update("a", false, transport()).count(UpdateReport.Status.AVAILABLE));
        assertTrue(this.prompts.isEmpty());
    }

    @Test
    void namesWhatAnotherServerFoundWhenThePlatformFails() {
        notes("a").save(List.of(PluginNote.of("Econ", "1.0", PlatformType.MODRINTH, "econ"))).join();
        this.latest.save(new LatestVersion("Econ", PlatformType.MODRINTH, "econ", "1.4"));
        UpdateReport report = update("a", true, new FakeTransport().answer("/project/econ", 500, Map.of(), new byte[0]));
        assertEquals(1, report.count(UpdateReport.Status.FAILED));
        assertTrue(report.lines().getFirst().contains("another server found 1.4"), report.lines().toString());
    }

    @Test
    void aNewVersionKeepsWhereThePluginComesFrom() {
        notes("a").save(List.of(PluginNote.of("Econ", "1.0", PlatformType.GITHUB, "acme/econ"))).join();
        notes("a").save(List.of(PluginNote.of("ECON", "1.2", null, ""))).join();
        assertEquals(1, store("a").pages().size());
        PluginNote note = store("a").named("Econ").orElseThrow();
        assertEquals("1.2", note.version());
        assertEquals("1.2", note.release());
        assertEquals("acme/econ", note.project());
    }

    private void write(String server, String name, String text) throws IOException {
        Files.writeString(Files.createDirectories(this.root.resolve(server).resolve("MCPackage/installed")).resolve(name + ".md"), text);
    }

    private VersionNotes store(String server) {
        return new VersionNotes(new PluginFolder(this.root.resolve(server).resolve("MCPackage")));
    }

    private NoteService notes(String server) {
        return new NoteService(store(server), this.latest, new AgentNoteReader(prompt -> {
            this.prompts.add(prompt);
            return CompletableFuture.completedFuture(this.answer);
        }), this.root.resolve(server));
    }

    private UpdateReport update(String server, boolean apply, FakeTransport http) {
        ProviderRegistry registry = ProviderRegistry.create(http,
                Map.of(PlatformType.MODRINTH, PlatformType.MODRINTH.defaultBaseUrl()), PlatformTokenSource.NONE, "test");
        return new UpdateService(registry, store(server), this.root.resolve(server), this.root.resolve(server).resolve("MCPackage/update"),
                Clock.systemUTC(), FileSelector.none("no AI"), notes(server), this.latest).update(apply).join();
    }

    private static FakeTransport transport() {
        return new FakeTransport()
                .text("/project/econ/version", "[{\"id\": \"id-1.1\", \"version_number\": \"1.1\", \"files\": [{\"filename\": "
                        + "\"econ-1.1.jar\", \"url\": \"https://cdn/econ.jar\", \"primary\": true}]}]")
                .bytes("https://cdn/econ.jar", FakeTransport.jar("name: Econ\nversion: 1.1\n"));
    }
}
