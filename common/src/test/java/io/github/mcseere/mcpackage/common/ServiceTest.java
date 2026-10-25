package io.github.mcseere.mcpackage.common;

import io.github.mcseere.mcpackage.api.model.InstalledPackage;
import io.github.mcseere.mcpackage.api.model.PlatformType;
import io.github.mcseere.mcpackage.api.model.ProviderSettings;
import io.github.mcseere.mcpackage.common.log.RunLogWriter;
import io.github.mcseere.mcpackage.common.provider.ProviderRegistry;
import io.github.mcseere.mcpackage.common.service.InstallReport;
import io.github.mcseere.mcpackage.common.service.InstallService;
import io.github.mcseere.mcpackage.common.service.SearchReport;
import io.github.mcseere.mcpackage.common.service.SearchService;
import io.github.mcseere.mcpackage.common.service.UpdateReport;
import io.github.mcseere.mcpackage.common.service.UpdateService;
import io.github.mcseere.mcpackage.common.state.PackageStateStore;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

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
        PackageStateStore store = new PackageStateStore(root.resolve("state"));
        InstallService install = new InstallService(modrinthOnly(modrinth("1.0")), store, root.resolve("plugins"),
                root.resolve("staging"), CLOCK);
        InstallReport report = install.install(PlatformType.MODRINTH, "econ", null, null, true, name -> false).join();
        assertTrue(report.success(), report.message());
        assertTrue(Files.exists(root.resolve("plugins/econ-1.0.jar")));
        assertEquals(List.of("Vault"), report.missing());
        assertEquals("1.0", store.find(PlatformType.MODRINTH, "econ").orElseThrow().version());

        InstallReport again = install.install(PlatformType.MODRINTH, "econ", null, "econ-1.0.jar", true, name -> true).join();
        assertFalse(again.success());
        assertTrue(again.message().contains("already installed"));
    }

    @Test
    void installFetchesTheNamedFileOrSaysWhichExist(@TempDir Path root) {
        PackageStateStore store = new PackageStateStore(root.resolve("state"));
        InstallService install = new InstallService(modrinthOnly(modrinth("1.0")), store, root.resolve("plugins"),
                root.resolve("staging"), CLOCK);
        InstallReport wrong = install.install(PlatformType.MODRINTH, "econ", "1.0", "missing.jar", false, name -> false).join();
        assertFalse(wrong.success());
        assertTrue(wrong.message().contains("econ-1.0.jar"), wrong.message());

        InstallReport named = install.install(PlatformType.MODRINTH, "econ", "1.0", "econ-1.0.jar", false, name -> false).join();
        assertTrue(named.success(), named.message());
        assertTrue(Files.exists(root.resolve("plugins/econ-1.0.jar")));
        // Left for the record tool: nothing is written, and the report carries what to record.
        assertFalse(named.recorded());
        assertTrue(store.find(PlatformType.MODRINTH, "econ").isEmpty());
        assertEquals("econ-1.0.jar", named.record().orElseThrow().fileName());
    }

    @Test
    void updateStagesNewerJarsUnderTheInstalledName(@TempDir Path root) {
        PackageStateStore store = new PackageStateStore(root.resolve("state"));
        store.record(new InstalledPackage(PlatformType.MODRINTH, "econ", "id-1.0", "1.0", "Econ.jar", "x"));
        store.record(new InstalledPackage(PlatformType.GITHUB, "acme/x", "v1", "v1", "X.jar", "x"));
        UpdateService update = new UpdateService(modrinthOnly(modrinth("1.1")), store, root.resolve("update"), CLOCK);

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

    @Test
    void logAppendsOneSectionPerRun(@TempDir Path root) throws Exception {
        RunLogWriter log = new RunLogWriter(root.resolve("logs"), CLOCK);
        Path file = log.append("search", "Console", "First.");
        log.append("update", "Steve", "Second.");
        assertEquals(root.resolve("logs/2026-10-25.md"), file);
        String text = Files.readString(file);
        assertTrue(text.startsWith("# MCPackage log — 2026-10-25\n"));
        assertTrue(text.contains("## 12:30:00 — search (by Console)\n\nFirst.\n"));
        assertTrue(text.contains("## 12:30:00 — update (by Steve)\n\nSecond.\n"));
    }
}
