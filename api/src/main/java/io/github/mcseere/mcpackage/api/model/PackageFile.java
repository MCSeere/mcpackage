package io.github.mcseere.mcpackage.api.model;

/**
 * One file attached to a version.
 *
 * @param name The file name.
 * @param url  Where the file is downloaded from.
 * @param size The size in bytes; {@code -1} when unknown.
 */
public record PackageFile(String name, String url, long size) {

    /**
     * Normalizes text fields so they are never null.
     */
    public PackageFile {
        name = Text.orEmpty(name);
        url = Text.orEmpty(url);
    }

    /**
     * Reports whether the file is a Java archive.
     *
     * @return True when the name ends in {@code .jar}.
     */
    public boolean isJar() {
        return this.name.toLowerCase(java.util.Locale.ROOT).endsWith(".jar");
    }
}
