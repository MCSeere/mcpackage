package io.github.mcseere.mcpackage.common.state;

import io.github.mcseere.mcpackage.api.model.InstalledPackage;
import io.github.mcseere.mcpackage.api.model.PlatformType;

import java.util.List;
import java.util.Optional;

/**
 * Where the records of what MCPackage installed are kept.
 *
 * <p>{@link PackageStateStore} keeps them in one JSON file per platform in the
 * plugin's data folder ({@code database.type: file}, the default).
 * {@code io.github.mcseere.mcpackage.common.central.CentralPackageStates} keeps
 * them on the central server ({@code database.type: central}). The calls block,
 * so they are made off the server thread, as the install and update services
 * already do.</p>
 */
public interface PackageStates {

    /**
     * Reads one platform's records.
     *
     * @param platform The platform.
     * @return The records; empty when none are kept yet.
     * @throws IllegalStateException When the records exist but cannot be read.
     */
    List<InstalledPackage> load(PlatformType platform);

    /**
     * Reads every platform's records.
     *
     * @return The records, platform by platform.
     * @throws IllegalStateException When records exist but cannot be read.
     */
    List<InstalledPackage> all();

    /**
     * Finds the record of one project.
     *
     * @param platform  The platform.
     * @param projectId The project, compared ignoring case.
     * @return The record, or empty when the project is not recorded.
     */
    default Optional<InstalledPackage> find(PlatformType platform, String projectId) {
        return load(platform).stream().filter(p -> p.projectId().equalsIgnoreCase(projectId)).findFirst();
    }

    /**
     * Writes a record, replacing any earlier one of the same project.
     *
     * @param record The record.
     * @throws RuntimeException When the record cannot be written.
     */
    void record(InstalledPackage record);

    /**
     * Removes the record of one project; removing one that is not there does nothing.
     *
     * @param platform  The platform.
     * @param projectId The project, compared ignoring case.
     * @throws RuntimeException When the record cannot be removed.
     */
    void remove(PlatformType platform, String projectId);
}
