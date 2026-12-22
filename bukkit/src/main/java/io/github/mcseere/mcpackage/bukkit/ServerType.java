package io.github.mcseere.mcpackage.bukkit;

/**
 * Names the software the server runs, for the AI that picks a release file.
 */
final class ServerType {

    /**
     * Prevents instantiation: this class is a holder of a static lookup.
     */
    private ServerType() {
    }

    /**
     * Names the server software.
     *
     * @param regionized Whether the server is Folia.
     * @return {@code Folia}, {@code Paper} or {@code Spigot}; a fork counts as what it is built on.
     */
    static String name(boolean regionized) {
        if (regionized) {
            return "Folia";
        }
        try {
            Class.forName("io.papermc.paper.event.player.AsyncChatEvent", false, ServerType.class.getClassLoader());
            return "Paper";
        } catch (ClassNotFoundException e) {
            return "Spigot";
        }
    }
}
