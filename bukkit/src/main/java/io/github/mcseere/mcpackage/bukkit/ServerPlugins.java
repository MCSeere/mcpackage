package io.github.mcseere.mcpackage.bukkit;

import org.bukkit.Bukkit;
import org.bukkit.plugin.Plugin;

/**
 * What the server has loaded, for dependency checks.
 */
public final class ServerPlugins {

    /**
     * Prevents instantiation: this class is a holder of a static lookup.
     */
    private ServerPlugins() {
    }

    /**
     * Reports whether a plugin of a given name is loaded.
     *
     * @param name The plugin name, compared ignoring case.
     * @return True when it is.
     */
    public static boolean isInstalled(String name) {
        for (Plugin loaded : Bukkit.getPluginManager().getPlugins()) {
            if (loaded.getName().equalsIgnoreCase(name)) {
                return true;
            }
        }
        return false;
    }
}
