package io.github.mcseere.mcpackage.common.service;

import io.github.mcengine.mclibs.common.version.VersionComparator;
import io.github.mcseere.mcpackage.api.IPlatformProvider;
import io.github.mcseere.mcpackage.api.model.InstalledPackage;
import io.github.mcseere.mcpackage.api.model.PackageVersion;
import io.github.mcseere.mcpackage.common.Failures;
import io.github.mcseere.mcpackage.common.provider.ProviderRegistry;
import io.github.mcseere.mcpackage.common.service.UpdateReport.Entry;
import io.github.mcseere.mcpackage.common.service.UpdateReport.Status;

import java.util.Optional;
import java.util.concurrent.CompletableFuture;

/**
 * One package compared with its platform's latest version: either finished, or
 * outdated and waiting for {@link UpdateApplier}.
 *
 * @param record   The package's record.
 * @param provider Its provider; null when finished.
 * @param latest   The newer version; null when finished.
 * @param entry    The finished entry; null when outdated.
 */
record UpdateCheck(InstalledPackage record, IPlatformProvider provider, PackageVersion latest, Entry entry) {

    /**
     * Checks one package against its platform's latest version.
     *
     * @param record   The package's record.
     * @param registry The providers in use.
     * @return A future completing with the check; it never fails.
     */
    static CompletableFuture<UpdateCheck> of(InstalledPackage record, ProviderRegistry registry) {
        Optional<IPlatformProvider> provider = registry.get(record.platform());
        if (provider.isEmpty()) {
            return CompletableFuture.completedFuture(done(new Entry(record, "", Status.SKIPPED,
                    record.platform().displayName() + " is disabled in the settings")));
        }
        return provider.get().latestVersion(record.projectId())
                .thenApply(latest -> isNewer(latest, record)
                        ? new UpdateCheck(record, provider.get(), latest, null)
                        : done(new Entry(record, latest.version(), Status.UP_TO_DATE, "")))
                .exceptionally(failure -> done(new Entry(record, "", Status.FAILED, Failures.message(failure))));
    }

    /**
     * Builds the check of a record whose jar is not on this server.
     *
     * @param record The record.
     * @return The finished check.
     */
    static UpdateCheck missing(InstalledPackage record) {
        return done(new Entry(record, "", Status.SKIPPED, "its jar " + record.fileName()
                + " is not in the plugins folder; uninstall it to remove the record"));
    }

    /**
     * Adds to a failed check what another server found.
     *
     * @param known The newest version in the database.
     * @return The failed check.
     */
    UpdateCheck failedBehind(String known) {
        return done(new Entry(this.record, known, Status.FAILED, this.entry.message() + "; another server found " + known));
    }

    /**
     * Builds a finished check.
     *
     * @param entry The entry.
     * @return The check.
     */
    private static UpdateCheck done(Entry entry) {
        return new UpdateCheck(entry.installed(), null, null, entry);
    }

    /**
     * Tells whether a newer version waits to be downloaded.
     *
     * @return True when outdated.
     */
    boolean outdated() {
        return this.entry == null;
    }

    /**
     * Decides whether a version replaces the installed one.
     *
     * @param latest The newest version the platform lists.
     * @param record The installed record.
     * @return True when it should be offered.
     */
    private static boolean isNewer(PackageVersion latest, InstalledPackage record) {
        if (latest.versionId().equals(record.versionId()) || VersionComparator.same(latest.version(), record.version())) {
            return false;
        }
        return VersionNumbers.isNewer(latest.version(), record.version());
    }
}
