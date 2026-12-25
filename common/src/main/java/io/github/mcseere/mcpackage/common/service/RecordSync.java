package io.github.mcseere.mcpackage.common.service;

import io.github.mcseere.mcpackage.api.model.InstalledPackage;
import io.github.mcseere.mcpackage.common.descriptor.JarDescriptorReader;
import io.github.mcseere.mcpackage.common.state.PackageStates;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Optional;

/**
 * Brings a record in line with the jar the server really runs.
 *
 * @param store            Where the records are kept.
 * @param pluginsDirectory The server's plugins folder.
 * @param updateDirectory  The update folder.
 */
record RecordSync(PackageStates store, Path pluginsDirectory, Path updateDirectory) {

    /**
     * A record after it was compared with its jar.
     *
     * @param record The record to check.
     * @param note   What was changed; empty when nothing was.
     */
    record Synced(InstalledPackage record, String note) {
    }

    /**
     * Compares a record with the version its jar in the plugins folder declares.
     *
     * <p>When they differ, the jar was replaced without MCPackage, so the
     * record is rewritten to the jar's version — and that version as its
     * version id, so the check compares version numbers — before the update
     * check runs. A jar that only adds or drops a word, such as
     * {@code 1.7.3-SNAPSHOT} for the release {@code 1.7.3}, is the recorded
     * one. A jar that is missing, unreadable or declares no version, or
     * one with an update already staged under its name, is left alone.</p>
     *
     * @param record The record.
     * @return The record to check, and what was changed.
     */
    Synced sync(InstalledPackage record) {
        if (Files.exists(this.updateDirectory.resolve(record.fileName()))) {
            return new Synced(record, "");
        }
        Optional<String> onDisk = JarDescriptorReader.version(this.pluginsDirectory.resolve(record.fileName()));
        if (onDisk.isEmpty() || VersionNumbers.same(onDisk.get(), record.version())) {
            return new Synced(record, "");
        }
        InstalledPackage actual = new InstalledPackage(record.platform(), record.projectId(), onDisk.get(), onDisk.get(),
                record.fileName(), record.installedAt());
        try {
            this.store.record(actual);
        } catch (IllegalStateException e) {
            return new Synced(actual, "the jar is " + onDisk.get() + ", not the recorded " + record.version()
                    + ", but the record could not be updated (" + e.getMessage() + "); ");
        }
        return new Synced(actual, "the jar is " + onDisk.get() + ", not the recorded " + record.version()
                + ", so the record was updated to match; ");
    }
}
