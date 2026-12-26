package io.github.mcseere.mcpackage.api.model;

/**
 * What is known about one plugin on this server. Only the name must be there: a person may tell the version first and
 * where the plugin comes from later.
 *
 * @param name        The plugin name.
 * @param version     The version on this server; empty when not known.
 * @param platform    Where it comes from; null when not known.
 * @param project     Its project there; empty when not known.
 * @param jar         The jar in the plugins folder; empty when not known.
 * @param release     The id of the version on the platform; the version when not known.
 * @param installedAt When it was installed, as an ISO-8601 instant; empty when not known.
 */
public record PluginNote(String name, String version, PlatformType platform, String project, String jar,
                         String release, String installedAt) {

    /** Normalizes text fields so they are never null. */
    public PluginNote {
        name = Text.orEmpty(name).strip();
        version = Text.orEmpty(version).strip();
        project = Text.orEmpty(project).strip();
        jar = Text.orEmpty(jar).strip();
        release = Text.orEmpty(release).isBlank() ? version : release.strip();
        installedAt = Text.orEmpty(installedAt).strip();
    }

    /**
     * Notes a plugin as a person names it.
     *
     * @param name     The plugin name.
     * @param version  Its version.
     * @param platform Where it comes from, or null.
     * @param project  Its project there, or null.
     * @return The note.
     */
    public static PluginNote of(String name, String version, PlatformType platform, String project) {
        return new PluginNote(name, version, platform, project, "", "", "");
    }

    /** {@return whether an update can work with it} */
    public boolean isComplete() {
        return hasSource() && !this.version.isEmpty() && !this.jar.isEmpty();
    }

    /** {@return whether the platform and the project are known} */
    public boolean hasSource() {
        return this.platform != null && !this.project.isEmpty();
    }

    /**
     * Fills what is not known from another note of the same plugin.
     *
     * @param other The other note.
     * @return This note with less missing.
     */
    public PluginNote filledFrom(PluginNote other) {
        String newVersion = this.version.isEmpty() ? other.version : this.version;
        PluginNote source = hasSource() ? this : other;
        boolean sameVersion = newVersion.equals(other.version);
        return new PluginNote(this.name, newVersion, source.platform, source.project,
                this.jar.isEmpty() ? other.jar : this.jar,
                sameVersion && this.release.equals(this.version) ? other.release : this.release,
                sameVersion && this.installedAt.isEmpty() ? other.installedAt : this.installedAt);
    }

    /**
     * Names the jar.
     *
     * @param fileName The jar in the plugins folder.
     * @return This note with the jar.
     */
    public PluginNote withJar(String fileName) {
        return new PluginNote(this.name, this.version, this.platform, this.project, fileName, this.release, this.installedAt);
    }

    /** {@return the record of a complete note} */
    public InstalledPackage toRecord() {
        return new InstalledPackage(this.platform, this.project, this.release, this.version, this.jar, this.installedAt);
    }
}
