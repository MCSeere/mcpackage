/**
 * Applies the updates MCPackage staged in its own update folder.
 *
 * <p>Bukkit only swaps jars from the server's {@code plugins/update/}, and only
 * under the same file name, so MCPackage, which stages into
 * {@code plugins/MCLibs/mcpackage/update/} under static names, does the swap itself:
 * see {@link io.github.mcseere.mcpackage.bukkit.update.UpdateFolderSwap}.</p>
 */
package io.github.mcseere.mcpackage.bukkit.update;
