package io.github.mcseere.mcpackage.bukkit;

/** Every setting of this plugin with its default. The database of MCLibs holds what differs. */
public final class DefaultSettings {

    /** YAML with a comment above each setting, which the AI reads. */
    public static final String YAML = """
        # The settings of MCPackage.
        #
        # The tokens of GitHub, GitLab, Modrinth and Hangar are not here. MCLibs keeps
        # them for every plugin: /mclibs token set <platform> <global|project>.

        http:
          # How long one request to a platform may take, in seconds (at least 5).
          timeout_seconds: 30

        search:
          # The most results per platform /package search shows (1 to 25).
          limit: 5

        # The newest version of each plugin that /package update found on any server.
        # MCPackage writes it. What this server runs is not here: it is in one text per
        # plugin, see /mclibs files list MCPackage.
        latest: {}

        # Each platform can be switched off or pointed at another API base URL. A base
        # URL must be https, except for a server on this machine; otherwise the
        # platform is switched off and the log says so.
        platforms:
          github:
            enabled: true
            base_url: https://api.github.com
          gitlab:
            enabled: true
            base_url: https://gitlab.com/api/v4
          modrinth:
            enabled: true
            base_url: https://api.modrinth.com/v2
          hangar:
            enabled: true
            base_url: https://hangar.papermc.io/api/v1
          spigotmc:
            enabled: true
            base_url: https://api.spigotmc.org/simple/0.2/index.php
        """;

    private DefaultSettings() {
    }
}
