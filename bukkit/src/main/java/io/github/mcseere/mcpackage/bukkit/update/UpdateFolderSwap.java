package io.github.mcseere.mcpackage.bukkit.update;

import io.github.mcseere.mcpackage.common.descriptor.JarDescriptorReader;

import java.io.IOException;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.DirectoryStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * Moves the jars staged in {@code plugins/MCLibs/mcpackage/update/} into
 * {@code plugins/}.
 *
 * <p>For each staged {@code .jar}: any other jar in {@code plugins/} that
 * declares the same plugin {@code name:} is deleted first — that is the older,
 * versioned file an update renamed, and Bukkit refuses to load two jars with
 * one name — then the staged jar is moved in, replacing a file of the same
 * name, which also removes it from the update folder. A file that is locked
 * or cannot be written is logged and left staged, so the next pass retries it;
 * a staged jar whose old copy could not be deleted is not moved in, so the
 * server never ends up with both.</p>
 *
 * <p>It runs twice: from {@code onLoad()}, which catches whatever a crash left
 * staged, and from a JVM shutdown hook, after the server has disabled its
 * plugins and released their jars. Bukkit has already opened every plugin jar
 * by the time any {@code onLoad()} runs, so either way a swapped jar runs from
 * the next start. Only {@code java.nio} and the descriptor reader are used, and
 * no lambdas, so the shutdown hook needs no class the plugin's class loader
 * would have to load after it was closed; {@link #preload} loads the rest
 * up front.</p>
 *
 * <p>The same passes delete the jars {@code /package uninstall} marked in
 * {@code plugins/MCLibs/mcpackage/uninstall/}, see {@link #removeUninstalled}.</p>
 */
public final class UpdateFolderSwap {

    /**
     * Prevents instantiation: this class is a holder of static helpers.
     */
    private UpdateFolderSwap() {
    }

    /**
     * Loads every class a later swap needs, so a swap run from a shutdown
     * hook after the plugin's class loader was closed still works.
     *
     * @param pluginJar MCPackage's own jar. A jar with a descriptor has to be read, or the
     *                  classes that parse one stay unloaded.
     */
    public static void preload(Path pluginJar) {
        JarDescriptorReader.name(pluginJar);
        isJar(Path.of("x.jar"));
        removeUninstalled(Path.of("mcpackage-preload-missing"), Path.of("mcpackage-preload-missing"), null);
    }

    /**
     * Moves every staged jar into the plugins folder.
     *
     * @param updateDirectory  MCPackage's update folder.
     * @param pluginsDirectory The server's plugins folder.
     * @param logger           Where each move and each failure is logged.
     * @return The file names moved in.
     */
    public static List<String> apply(Path updateDirectory, Path pluginsDirectory, Logger logger) {
        List<String> moved = new ArrayList<>();
        if (!Files.isDirectory(updateDirectory)) {
            return moved;
        }
        for (Path staged : jars(updateDirectory, logger)) {
            String fileName = staged.getFileName().toString();
            Path target = pluginsDirectory.resolve(fileName);
            if (!removeOtherCopies(staged, target, pluginsDirectory, logger)) {
                continue;
            }
            try {
                Files.createDirectories(pluginsDirectory);
                move(staged, target);
                moved.add(fileName);
                logger.info("Applied the staged update " + fileName + " to the plugins folder.");
            } catch (IOException | SecurityException e) {
                logger.log(Level.WARNING, "Could not move the staged update " + fileName + " into the plugins folder ("
                        + e.getMessage() + "); it stays in " + updateDirectory + " and is retried on the next start.");
            }
        }
        return moved;
    }

    /**
     * Deletes the jars {@code /package uninstall} marked, then the markers.
     *
     * <p>Each marker in the uninstall folder is named after the jar to delete
     * from the plugins folder. A jar that cannot be deleted keeps its marker,
     * so the next pass retries it; a marker whose jar is already gone is just
     * removed. Run it before {@link #apply}, whose staged updates the
     * uninstall already discarded.</p>
     *
     * @param uninstallDirectory MCPackage's uninstall folder.
     * @param pluginsDirectory   The server's plugins folder.
     * @param logger             Where each deletion and each failure is logged.
     * @return The file names deleted from the plugins folder.
     */
    public static List<String> removeUninstalled(Path uninstallDirectory, Path pluginsDirectory, Logger logger) {
        List<String> removed = new ArrayList<>();
        if (!Files.isDirectory(uninstallDirectory)) {
            return removed;
        }
        for (Path marker : jars(uninstallDirectory, logger)) {
            String fileName = marker.getFileName().toString();
            try {
                if (Files.deleteIfExists(pluginsDirectory.resolve(fileName))) {
                    removed.add(fileName);
                    logger.info("Uninstalled " + fileName + " from the plugins folder.");
                }
                Files.delete(marker);
            } catch (IOException | SecurityException e) {
                logger.log(Level.WARNING, "Could not uninstall " + fileName + " (" + e.getMessage()
                        + "); it is retried on the next start.");
            }
        }
        return removed;
    }

    /**
     * Deletes the other jars in the plugins folder that declare the same
     * plugin as a staged one.
     *
     * @param staged           The staged jar.
     * @param target           Where it is moved to; never deleted here.
     * @param pluginsDirectory The server's plugins folder.
     * @param logger           Where deletions and failures are logged.
     * @return True when none is left, so the staged jar may move in.
     */
    private static boolean removeOtherCopies(Path staged, Path target, Path pluginsDirectory, Logger logger) {
        String declared = JarDescriptorReader.name(staged).orElse("");
        if (declared.isEmpty() || !Files.isDirectory(pluginsDirectory)) {
            return true;
        }
        for (Path other : jars(pluginsDirectory, logger)) {
            if (other.getFileName().equals(target.getFileName())
                    || !declared.equalsIgnoreCase(JarDescriptorReader.name(other).orElse(""))) {
                continue;
            }
            try {
                Files.delete(other);
                logger.info("Removed " + other.getFileName() + ", the older jar of " + declared + ", for "
                        + target.getFileName() + ".");
            } catch (IOException | SecurityException e) {
                logger.log(Level.WARNING, "Could not remove " + other.getFileName() + ", the older jar of " + declared
                        + " (" + e.getMessage() + "); " + staged.getFileName() + " stays staged so both are never loaded.");
                return false;
            }
        }
        return true;
    }

    /**
     * Lists the jars directly in a folder, skipping partial downloads.
     *
     * @param directory The folder.
     * @param logger    Where a listing failure is logged.
     * @return The jars.
     */
    private static List<Path> jars(Path directory, Logger logger) {
        List<Path> jars = new ArrayList<>();
        try (DirectoryStream<Path> files = Files.newDirectoryStream(directory)) {
            for (Path file : files) {
                if (isJar(file) && Files.isRegularFile(file)) {
                    jars.add(file);
                }
            }
        } catch (IOException | SecurityException e) {
            logger.log(Level.WARNING, "Could not list " + directory + ": " + e.getMessage());
        }
        return jars;
    }

    /**
     * Tells whether a path names a jar.
     *
     * @param file The path.
     * @return True for a {@code .jar}.
     */
    private static boolean isJar(Path file) {
        return file.getFileName().toString().toLowerCase(Locale.ROOT).endsWith(".jar");
    }

    /**
     * Moves a file, replacing the target, atomically where the file system can.
     *
     * @param source The file.
     * @param target Where it goes.
     * @throws IOException When it cannot be moved.
     */
    private static void move(Path source, Path target) throws IOException {
        try {
            Files.move(source, target, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
        } catch (AtomicMoveNotSupportedException e) {
            Files.move(source, target, StandardCopyOption.REPLACE_EXISTING);
        }
    }
}
