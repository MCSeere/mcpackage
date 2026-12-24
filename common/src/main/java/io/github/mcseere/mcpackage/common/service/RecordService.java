package io.github.mcseere.mcpackage.common.service;

import io.github.mcseere.mcpackage.api.ProviderException;
import io.github.mcseere.mcpackage.api.ProviderException.Reason;
import io.github.mcseere.mcpackage.api.model.InstalledPackage;
import io.github.mcseere.mcpackage.api.model.PlatformType;
import io.github.mcseere.mcpackage.common.state.PackageStateStore;
import io.github.mcseere.mcpackage.common.state.PackageStates;

import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.CompletableFuture;

/**
 * Reads and writes the records of installed packages off the calling thread,
 * since the records may be on the central server.
 */
public final class RecordService {

    private final PackageStates store;
    private final Path pluginsDirectory;

    /**
     * @param store            Where the records are kept.
     * @param pluginsDirectory The server's plugins folder.
     */
    public RecordService(PackageStates store, Path pluginsDirectory) {
        this.store = store;
        this.pluginsDirectory = pluginsDirectory;
    }

    /**
     * @return Every record; fails with {@link IllegalStateException} when the records cannot be read.
     */
    public CompletableFuture<List<InstalledPackage>> all() {
        return CompletableFuture.supplyAsync(this.store::all);
    }

    /**
     * @param platform  The platform.
     * @param projectId The project, compared ignoring case.
     * @return The record, if any; fails with {@link IllegalStateException} when the records cannot be read.
     */
    public CompletableFuture<Optional<InstalledPackage>> find(PlatformType platform, String projectId) {
        return CompletableFuture.supplyAsync(() -> this.store.find(platform, projectId));
    }

    /**
     * Reads one platform's records only when that needs no network request.
     *
     * @param platform The platform.
     * @return The records; empty when they are on the central server or cannot be read.
     */
    public List<InstalledPackage> local(PlatformType platform) {
        if (!(this.store instanceof PackageStateStore files)) {
            return List.of();
        }
        try {
            return files.load(platform);
        } catch (IllegalStateException e) {
            return List.of();
        }
    }

    /**
     * Records a jar that is already in the plugins folder.
     *
     * @param record The record.
     * @return A future that fails with {@link ProviderException} when the jar is not there or the record
     *         cannot be written.
     */
    public CompletableFuture<Void> record(InstalledPackage record) {
        return CompletableFuture.runAsync(() -> recordNow(record));
    }

    private void recordNow(InstalledPackage record) {
        Path jar = this.pluginsDirectory.resolve(record.fileName()).normalize();
        if (!jar.getParent().equals(this.pluginsDirectory.normalize()) || !Files.isRegularFile(jar)) {
            throw new ProviderException(Reason.NOT_FOUND, "There is no " + record.fileName()
                    + " in the plugins folder; download it first.");
        }
        try {
            this.store.record(record);
        } catch (IllegalStateException | UncheckedIOException e) {
            throw new ProviderException(Reason.STORAGE, e.getMessage(), e);
        }
    }
}
