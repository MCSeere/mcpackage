package io.github.mcseere.mcpackage.bukkit.command.sub;

import io.github.mcseere.mcpackage.api.Permissions;
import org.bukkit.ChatColor;
import org.bukkit.command.CommandSender;

import java.util.function.BooleanSupplier;

/**
 * {@code /package reload}: rereads {@code config.yml} and rebuilds the
 * providers, so a new token or a disabled platform takes effect without a
 * restart.
 */
public final class HandleReload implements Subcommand {

    /**
     * Rebuilds the runtime, answering whether it worked.
     */
    private final BooleanSupplier reload;

    /**
     * Builds the subcommand.
     *
     * @param reload Rebuilds the runtime, answering whether it worked.
     */
    public HandleReload(BooleanSupplier reload) {
        this.reload = reload;
    }

    @Override
    public String name() {
        return "reload";
    }

    @Override
    public String permission() {
        return Permissions.RELOAD;
    }

    @Override
    public String usage() {
        return "";
    }

    @Override
    public String description() {
        return "Reread config.yml.";
    }

    @Override
    public void run(CommandSender sender, String[] args) {
        if (this.reload.getAsBoolean()) {
            sender.sendMessage(ChatColor.GREEN + "[MCPackage] Reloaded config.yml.");
        } else {
            sender.sendMessage(ChatColor.RED + "[MCPackage] Could not reload config.yml; the previous settings stay. See the console.");
        }
    }
}
