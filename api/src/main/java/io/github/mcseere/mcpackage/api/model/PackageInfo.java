package io.github.mcseere.mcpackage.api.model;

/**
 * One project found by a search.
 *
 * @param platform    The platform it was found on.
 * @param projectId   The id to address it by on that platform.
 * @param name        The project's display name.
 * @param author      Who publishes it; empty when unknown.
 * @param description A one-line summary; empty when there is none.
 * @param url         Its page on the platform; empty when unknown.
 * @param downloads   Its download count, or stars where the platform counts no
 *                    downloads; {@code -1} when unknown.
 */
public record PackageInfo(PlatformType platform, String projectId, String name, String author,
                          String description, String url, long downloads) {

    /**
     * Normalizes text fields so they are never null.
     */
    public PackageInfo {
        projectId = Text.orEmpty(projectId);
        name = Text.orEmpty(name);
        author = Text.orEmpty(author);
        description = Text.orEmpty(description);
        url = Text.orEmpty(url);
    }
}
