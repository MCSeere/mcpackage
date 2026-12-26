package io.github.mcseere.mcpackage.common.state;

import io.github.mcseere.mcpackage.api.model.PlatformType;

/**
 * The newest version of one plugin.
 *
 * @param plugin   The plugin name.
 * @param platform Where it comes from.
 * @param project  Its project there.
 * @param version  The newest version.
 */
public record LatestVersion(String plugin, PlatformType platform, String project, String version) {
}
