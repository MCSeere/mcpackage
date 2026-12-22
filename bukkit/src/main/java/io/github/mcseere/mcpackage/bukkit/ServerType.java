package io.github.mcseere.mcpackage.bukkit;

import io.github.mcengine.mclibs.bukkit.scheduler.PlatformScheduler;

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
     * @param scheduler The server's schedulers, which know Folia.
     * @return {@code Folia}, {@code Paper} or {@code Spigot}; a fork counts as what it is built on.
     */
    static String name(PlatformScheduler scheduler) {
        if (scheduler.isRegionized()) {
            return "Folia";
        }
        try {
            Class.forName("com.destroystokyo.paper.PaperConfig");
            return "Paper";
        } catch (ClassNotFoundException e) {
            return "Spigot";
        }
    }
}
