package io.github.mcseere.mcpackage.api.model;

/**
 * How a version relates to a plugin it names.
 */
public enum DependencyKind {
    /** It does not load without the other plugin. */
    REQUIRED,
    /** It uses the other plugin when present. */
    OPTIONAL,
    /** It must not be installed beside the other plugin. */
    INCOMPATIBLE,
    /** It already carries the other plugin inside its own jar. */
    EMBEDDED
}
