package io.github.mcseere.mcpackage.common.service;

import io.github.mcengine.mclibs.common.log.PluginLog;
import io.github.mcseere.mcpackage.api.model.InstalledPackage;
import io.github.mcseere.mcpackage.api.model.PlatformType;
import io.github.mcseere.mcpackage.api.model.PluginNote;
import io.github.mcseere.mcpackage.common.service.UpdateReport.Entry;
import io.github.mcseere.mcpackage.common.service.UpdateReport.Status;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CompletableFuture;

import static org.junit.jupiter.api.Assertions.assertEquals;

/** Checks what each operation writes to the log. */
class PackageLogTest {

    private static final PlatformType MODRINTH = PlatformType.fromId("modrinth").orElseThrow();
    private static final InstalledPackage ECON = new InstalledPackage(MODRINTH, "econ", "v1", "1.0", "Econ.jar", "now");

    private final List<String> written = new ArrayList<>();
    private final PackageLog log = new PackageLog(PluginLog.to(entry ->
            this.written.add(entry.type() + " " + entry.attributes())));

    @Test
    void installsAndRemovalsSayWhatHappened() {
        this.log.installed(MODRINTH, "econ", done(new InstallReport(MODRINTH, "econ", true, "installed", List.of(),
                List.of(), "", ECON, true)));
        this.log.installed(MODRINTH, "econ", done(InstallReport.skipped(MODRINTH, "econ", "twice")));
        this.log.uninstalled(MODRINTH, "econ", done(UninstallReport.failed(MODRINTH, "econ", "not installed")));
        this.log.recorded(ECON, CompletableFuture.failedFuture(new IllegalStateException("no jar")));
        this.log.saved(done(List.of(PluginNote.of("Econ", "1.0", null, ""))));

        assertEquals(List.of(
                "package.installed {platform=modrinth, project=econ, version=1.0, file=Econ.jar, result=done}",
                "package.installed {platform=modrinth, project=econ, result=skipped, reason=twice}",
                "package.uninstalled {platform=modrinth, project=econ, result=failed, reason=not installed}",
                "package.recorded {platform=modrinth, project=econ, version=1.0, file=Econ.jar, result=failed, reason=no jar}",
                "version.saved {plugin=Econ, version=1.0, result=done}"), this.written);
    }

    @Test
    void anUpdateWritesTheCheckAndEveryPluginItChanged() {
        this.log.updated(done(new UpdateReport(true, List.of(new Entry(ECON, "2.0", Status.UPDATED, ""),
                new Entry(ECON, "1.0", Status.UP_TO_DATE, ""), new Entry(ECON, "2.0", Status.FAILED, "offline")), List.of(), "")));

        assertEquals(List.of(
                "updates.checked {apply=true, checked=3, updated=1, available=0, failed=1, unclear=0, result=done}",
                "package.updated {platform=modrinth, project=econ, from=1.0, to=2.0, result=done}",
                "package.updated {platform=modrinth, project=econ, from=1.0, to=2.0, result=failed, reason=offline}"), this.written);
    }

    private static <T> CompletableFuture<T> done(T answer) {
        return CompletableFuture.completedFuture(answer);
    }
}
