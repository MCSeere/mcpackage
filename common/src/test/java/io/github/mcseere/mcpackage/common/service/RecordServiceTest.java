package io.github.mcseere.mcpackage.common.service;

import io.github.mcengine.mclibs.common.disk.PluginFolder;
import io.github.mcseere.mcpackage.api.ProviderException;
import io.github.mcseere.mcpackage.api.model.InstalledPackage;
import io.github.mcseere.mcpackage.api.model.PlatformType;
import io.github.mcseere.mcpackage.common.provider.ProviderRegistry;
import io.github.mcseere.mcpackage.common.state.VersionNotes;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.EnumMap;
import java.util.List;
import java.util.concurrent.CompletionException;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertThrows;

class RecordServiceTest {

    @TempDir
    Path data;

    @Test
    void recordsOnlyJarsThatLieInThePluginsFolder() throws IOException {
        Path plugins = Files.createDirectories(this.data.resolve("plugins"));
        Files.createFile(this.data.resolve("outside.jar"));
        Files.createFile(plugins.resolve("Econ.jar"));
        RecordService records = new RecordService(new VersionNotes(new PluginFolder(this.data)), plugins);

        for (String name : List.of("../outside.jar", "Missing.jar", "")) {
            CompletionException refused = assertThrows(CompletionException.class,
                    () -> records.record(record(name)).join(), name);
            assertInstanceOf(ProviderException.class, refused.getCause());
        }
        records.record(record("Econ.jar")).join();
        assertEquals(List.of(record("Econ.jar")), records.local(PlatformType.GITHUB));
        assertEquals(List.of(record("Econ.jar")), records.all().join());
    }

    @Test
    void aPlatformThatIsOffFailsTheFuture() {
        PlatformQueries queries = new PlatformQueries(new ProviderRegistry(new EnumMap<>(PlatformType.class)));
        CompletionException off = assertThrows(CompletionException.class,
                () -> queries.latestVersion(PlatformType.GITHUB, "a/b").join());
        assertEquals("GitHub is disabled in the settings of MCPackage.", off.getCause().getMessage());
    }

    private static InstalledPackage record(String fileName) {
        return new InstalledPackage(PlatformType.GITHUB, "acme/econ", "1", "1", fileName, "");
    }
}
