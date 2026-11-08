package io.github.mcseere.mcpackage.common.ai;

import io.github.mcseere.mcpackage.api.model.PackageFile;
import io.github.mcseere.mcpackage.api.model.PackageVersion;

import java.util.List;

/**
 * Which of a version's files a choice is made between.
 *
 * <p>Only {@code .jar} files are offered: nothing else is a plugin, and every
 * file left out is a token not spent. A version with a single jar needs no
 * choice at all, so it never reaches the AI.</p>
 */
public final class JarChoices {

    /**
     * Prevents instantiation: this class is a holder of static helpers.
     */
    private JarChoices() {
    }

    /**
     * Lists a version's jars.
     *
     * @param version The version.
     * @return The jar file names, in the platform's order.
     */
    public static List<String> jars(PackageVersion version) {
        return version.files().stream().filter(PackageFile::isJar).map(PackageFile::name).toList();
    }

    /**
     * Tells whether a version has more than one jar to choose between.
     *
     * @param version The version.
     * @return True when the AI should be asked.
     */
    public static boolean needsChoice(PackageVersion version) {
        return jars(version).size() > 1;
    }

    /**
     * Describes a version as a question for the AI.
     *
     * @param version       The version.
     * @param installedFile The file name the server runs now; empty for a new install.
     * @return The choice.
     */
    public static FileChoice choice(PackageVersion version, String installedFile) {
        return new FileChoice(version.platform().id() + ":" + version.projectId(), version.version(), installedFile,
                jars(version));
    }
}
