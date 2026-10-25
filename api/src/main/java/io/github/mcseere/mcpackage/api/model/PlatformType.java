package io.github.mcseere.mcpackage.api.model;

import java.util.Locale;
import java.util.Optional;

/**
 * The package platforms MCPackage can install from.
 *
 * <p>Each carries the id used in commands, configuration and tool names, the
 * name shown to people, the API base URL it defaults to, and the state file its
 * installed packages are recorded in.</p>
 */
public enum PlatformType {

    /** GitHub releases. */
    GITHUB("github", "GitHub", "https://api.github.com", "github.json"),
    /** GitLab releases. */
    GITLAB("gitlab", "GitLab", "https://gitlab.com/api/v4", "gitlab.json"),
    /** Modrinth projects. */
    MODRINTH("modrinth", "Modrinth", "https://api.modrinth.com/v2", "modrinth.json"),
    /** Hangar, PaperMC's plugin repository. */
    HANGAR("hangar", "Hangar", "https://hangar.papermc.io/api/v1", "papermc.json"),
    /** SpigotMC resources. */
    SPIGOTMC("spigotmc", "SpigotMC", "https://api.spigotmc.org/simple/0.2/index.php", "spigotmc.json");

    /**
     * The lowercase id used in commands, configuration and tool names.
     */
    private final String id;

    /**
     * The name shown to people.
     */
    private final String displayName;

    /**
     * The API base URL used when the configuration names none.
     */
    private final String defaultBaseUrl;

    /**
     * The state file this platform's installed packages are recorded in.
     */
    private final String stateFile;

    /**
     * Builds a platform constant.
     *
     * @param id             The lowercase id.
     * @param displayName    The name shown to people.
     * @param defaultBaseUrl The default API base URL.
     * @param stateFile      The state file name.
     */
    PlatformType(String id, String displayName, String defaultBaseUrl, String stateFile) {
        this.id = id;
        this.displayName = displayName;
        this.defaultBaseUrl = defaultBaseUrl;
        this.stateFile = stateFile;
    }

    /**
     * Gets the lowercase id.
     *
     * @return The id, such as {@code modrinth}.
     */
    public String id() {
        return this.id;
    }

    /**
     * Gets the name shown to people.
     *
     * @return The display name, such as {@code Modrinth}.
     */
    public String displayName() {
        return this.displayName;
    }

    /**
     * Gets the API base URL used when the configuration names none.
     *
     * @return The default base URL, without a trailing slash.
     */
    public String defaultBaseUrl() {
        return this.defaultBaseUrl;
    }

    /**
     * Gets the state file this platform's installed packages are recorded in.
     *
     * @return The file name, such as {@code modrinth.json}.
     */
    public String stateFile() {
        return this.stateFile;
    }

    /**
     * Finds a platform by its id or display name, ignoring case.
     *
     * <p>{@code papermc} is accepted for {@link #HANGAR}, matching its state file.</p>
     *
     * @param value The id or name; may be null.
     * @return The platform, or empty when nothing matches.
     */
    public static Optional<PlatformType> fromId(String value) {
        if (value == null) {
            return Optional.empty();
        }
        String key = value.strip().toLowerCase(Locale.ROOT);
        if ("papermc".equals(key)) {
            return Optional.of(HANGAR);
        }
        for (PlatformType type : values()) {
            if (type.id.equals(key) || type.displayName.toLowerCase(Locale.ROOT).equals(key)) {
                return Optional.of(type);
            }
        }
        return Optional.empty();
    }
}
