package io.github.mcseere.mcpackage.common.service;

import io.github.mcseere.mcpackage.api.model.InstalledPackage;
import io.github.mcseere.mcpackage.common.descriptor.JarDescriptorReader;
import io.github.mcseere.mcpackage.common.service.UpdateReport.Entry;
import io.github.mcseere.mcpackage.common.service.UpdateReport.Status;
import io.github.mcseere.mcpackage.common.state.LatestVersion;
import io.github.mcseere.mcpackage.common.state.LatestVersions;

import java.nio.file.Path;
import java.util.Map;
import java.util.function.UnaryOperator;

/**
 * Keeps the newest version of each plugin in the shared database. A version the platform just named is saved there. When
 * the platform does not answer, the note of this server is compared with what another server found.
 *
 * @param latest           The newest versions all servers share.
 * @param pluginsDirectory The server's plugins folder, where a jar tells the name of its plugin.
 */
record NewestVersions(LatestVersions latest, Path pluginsDirectory) {

    /** {@return the comparison for one run, which reads the database once} */
    UnaryOperator<UpdateCheck> compare() {
        Map<String, LatestVersion> known = this.latest.all();
        return check -> {
            InstalledPackage record = check.record();
            String plugin = JarDescriptorReader.name(this.pluginsDirectory.resolve(record.fileName()))
                    .orElseGet(() -> record.fileName().replaceFirst("(?i)\\.jar$", ""));
            LatestVersion earlier = known.get(LatestVersions.key(plugin));
            String found = check.outdated() ? check.latest().version() : check.entry().latest();
            if (!found.isEmpty()) {
                LatestVersion now = new LatestVersion(plugin, record.platform(), record.projectId(), found);
                if (!now.equals(earlier)) {
                    this.latest.save(now);
                }
                return check;
            }
            return check.entry().status() == Status.FAILED && earlier != null
                    && VersionNumbers.isNewer(earlier.version(), record.version()) ? check.failedBehind(earlier.version()) : check;
        };
    }
}
