package io.github.mcseere.mcpackage.common.service;

import io.github.mcseere.mcpackage.api.IPlatformProvider;
import io.github.mcseere.mcpackage.api.model.InstalledPackage;
import io.github.mcseere.mcpackage.api.model.PackageFile;
import io.github.mcseere.mcpackage.api.model.PackageVersion;
import io.github.mcseere.mcpackage.common.Failures;
import io.github.mcseere.mcpackage.common.provider.ProviderRegistry;
import io.github.mcseere.mcpackage.common.service.UpdateReport.Entry;
import io.github.mcseere.mcpackage.common.service.UpdateReport.Status;
import io.github.mcseere.mcpackage.common.state.PackageStateStore;
import io.github.mcseere.mcpackage.common.version.VersionComparator;

import java.nio.file.Path;
import java.time.Clock;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.CompletableFuture;

/**
 * Checks every recorded package for a newer version and, when asked, downloads
 * it.
 *
 * <p>A newer jar is written to the server's update folder under the file name
 * the package already has, which is how Bukkit replaces a plugin on its next
 * restart: the running plugin is never touched. Packages are checked one after
 * another rather than all at once, to stay inside the platforms' rate limits,
 * and one failing does not stop the rest.</p>
 */
public final class UpdateService {

    /**
     * The providers in use.
     */
    private final ProviderRegistry registry;

    /**
     * The state files.
     */
    private final PackageStateStore store;

    /**
     * The server's update folder.
     */
    private final Path updateDirectory;

    /**
     * The clock update times are read from.
     */
    private final Clock clock;

    /**
     * Builds the service.
     *
     * @param registry        The providers in use.
     * @param store           The state files.
     * @param updateDirectory The server's update folder.
     * @param clock           The clock update times are read from.
     */
    public UpdateService(ProviderRegistry registry, PackageStateStore store, Path updateDirectory, Clock clock) {
        this.registry = registry;
        this.store = store;
        this.updateDirectory = updateDirectory;
        this.clock = clock;
    }

    /**
     * Checks every recorded package.
     *
     * @param apply True to download newer versions, false to only report them.
     * @return A future completing with the report; it never fails.
     */
    public CompletableFuture<UpdateReport> update(boolean apply) {
        List<InstalledPackage> records;
        try {
            records = this.store.all();
        } catch (IllegalStateException e) {
            return CompletableFuture.completedFuture(new UpdateReport(apply, List.of(), e.getMessage()));
        }
        List<Entry> entries = new ArrayList<>();
        CompletableFuture<Void> chain = CompletableFuture.completedFuture(null);
        for (InstalledPackage record : records) {
            chain = chain.thenCompose(ignored -> check(record, apply)).thenAccept(entries::add);
        }
        return chain.thenApply(done -> new UpdateReport(apply, entries, ""));
    }

    /**
     * Checks, and possibly updates, one package.
     *
     * @param record The package's record.
     * @param apply  True to download a newer version.
     * @return A future completing with its entry; it never fails.
     */
    private CompletableFuture<Entry> check(InstalledPackage record, boolean apply) {
        Optional<IPlatformProvider> provider = this.registry.get(record.platform());
        if (provider.isEmpty()) {
            return CompletableFuture.completedFuture(new Entry(record, "", Status.SKIPPED,
                    record.platform().displayName() + " is disabled in config.yml"));
        }
        return provider.get().latestVersion(record.projectId())
                .thenCompose(latest -> {
                    if (!isNewer(latest, record)) {
                        return CompletableFuture.completedFuture(new Entry(record, latest.version(), Status.UP_TO_DATE, ""));
                    }
                    if (!apply) {
                        return CompletableFuture.completedFuture(new Entry(record, latest.version(), Status.AVAILABLE, ""));
                    }
                    // No agent chooses here, so the new version's jar is picked as PackageVersion#jar() does.
                    Optional<PackageFile> jar = latest.jar();
                    if (jar.isEmpty()) {
                        return CompletableFuture.completedFuture(new Entry(record, latest.version(), Status.FAILED,
                                "version " + latest.version() + " has no .jar file"));
                    }
                    return provider.get().download(record.projectId(), latest.versionId(), jar.get().name(),
                                    this.updateDirectory, record.fileName())
                            .thenApply(download -> {
                                this.store.record(new InstalledPackage(record.platform(), record.projectId(),
                                        download.versionId(), download.version(), record.fileName(),
                                        Instant.now(this.clock).toString()));
                                return new Entry(record, latest.version(), Status.UPDATED,
                                        "staged in the update folder, applies on the next restart");
                            });
                })
                .exceptionally(failure -> new Entry(record, "", Status.FAILED, Failures.message(failure)));
    }

    /**
     * Decides whether a version replaces the installed one.
     *
     * <p>When both versions read as version numbers the newer number wins.
     * Otherwise any different version id counts as newer, since the platform
     * lists it as its latest.</p>
     *
     * @param latest The newest version the platform lists.
     * @param record The installed record.
     * @return True when it should be offered.
     */
    static boolean isNewer(PackageVersion latest, InstalledPackage record) {
        if (latest.versionId().equals(record.versionId()) || VersionComparator.same(latest.version(), record.version())) {
            return false;
        }
        boolean numbered = latest.version().matches("(?i)v?\\d.*") && record.version().matches("(?i)v?\\d.*");
        return !numbered || VersionComparator.isNewer(latest.version(), record.version());
    }
}
