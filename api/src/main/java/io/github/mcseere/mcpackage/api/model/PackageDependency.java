package io.github.mcseere.mcpackage.api.model;

/**
 * A plugin a version depends on.
 *
 * @param name      The dependency's plugin or project name.
 * @param projectId Its id on the same platform; empty when the platform names
 *                  it only by plugin name.
 * @param kind      How the version relates to it.
 */
public record PackageDependency(String name, String projectId, DependencyKind kind) {

    /**
     * Normalizes fields so they are never null.
     */
    public PackageDependency {
        name = Text.orEmpty(name);
        projectId = Text.orEmpty(projectId);
        kind = (kind == null) ? DependencyKind.REQUIRED : kind;
    }
}
