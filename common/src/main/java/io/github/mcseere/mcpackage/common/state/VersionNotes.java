package io.github.mcseere.mcpackage.common.state;

import io.github.mcengine.mclibs.api.disk.DiskFolder;
import io.github.mcseere.mcpackage.api.model.InstalledPackage;
import io.github.mcseere.mcpackage.api.model.PlatformType;
import io.github.mcseere.mcpackage.api.model.PluginNote;

import java.io.UncheckedIOException;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * The versions of the plugins on this server, one text file per plugin in {@code installed/} of MCPackage's folder.
 *
 * <p>They are files of this server and not rows of the database, because servers that share a database run different
 * versions. A person or an agent may write a file too, in any words.</p>
 */
public final class VersionNotes implements PackageStates {

    /** The folder of the notes. */
    public static final String FOLDER = "installed";

    private static final String ENDING = ".md";

    /**
     * A note as it is on the disk.
     *
     * @param note What MCPackage can read in it.
     * @param text The whole text.
     */
    public record Page(PluginNote note, String text) {
    }

    private final DiskFolder folder;
    private volatile List<InstalledPackage> known;

    /**
     * Opens the notes.
     *
     * @param folder MCPackage's folder.
     */
    public VersionNotes(DiskFolder folder) {
        this.folder = folder;
    }

    /**
     * Reads every note, also those an update cannot work with yet.
     *
     * @return The notes in the order of their names.
     * @throws IllegalStateException When a note cannot be read.
     */
    public synchronized List<Page> pages() {
        List<Page> pages = new ArrayList<>();
        for (String path : this.folder.list(FOLDER)) {
            if (path.endsWith(ENDING)) {
                try {
                    String text = this.folder.read(path).orElse("");
                    pages.add(new Page(NoteText.read(nameOf(path), text), text));
                } catch (UncheckedIOException e) {
                    throw new IllegalStateException("Could not read " + path + ": " + e.getCause().getMessage(), e);
                }
            }
        }
        return pages;
    }

    /**
     * Finds the note of a plugin.
     *
     * @param name The plugin name, compared ignoring case.
     * @return The note, empty when there is none.
     */
    public Optional<PluginNote> named(String name) {
        return pages().stream().map(Page::note).filter(note -> note.name().equalsIgnoreCase(fileName(name))).findFirst();
    }

    /**
     * Writes a note, in place of the earlier one of that plugin.
     *
     * @param note The note.
     */
    public synchronized void save(PluginNote note) {
        named(note.name()).ifPresent(earlier -> this.folder.delete(pathOf(earlier.name())));
        this.folder.write(pathOf(note.name()), NoteText.write(note));
        this.known = null;
    }

    @Override
    public List<InstalledPackage> all() {
        List<InstalledPackage> records = pages().stream().map(Page::note).filter(PluginNote::isComplete)
                .map(PluginNote::toRecord).toList();
        this.known = records;
        return records;
    }

    /** {@inheritDoc} They are kept in memory, because tab completion asks on every key. */
    @Override
    public List<InstalledPackage> known() {
        List<InstalledPackage> records = this.known;
        return records == null ? all() : records;
    }

    @Override
    public List<InstalledPackage> load(PlatformType platform) {
        return all().stream().filter(record -> record.platform() == platform).toList();
    }

    @Override
    public synchronized void record(InstalledPackage record) {
        String jar = record.fileName();
        String name = noteOf(record.platform(), record.projectId()).map(PluginNote::name)
                .orElseGet(() -> jar.replaceFirst("(?i)\\.jar$", ""));
        save(new PluginNote(name, record.version(), record.platform(), record.projectId(), jar, record.versionId(),
                record.installedAt()));
    }

    @Override
    public synchronized void remove(PlatformType platform, String projectId) {
        noteOf(platform, projectId).ifPresent(note -> this.folder.delete(pathOf(note.name())));
        this.known = null;
    }

    private Optional<PluginNote> noteOf(PlatformType platform, String projectId) {
        return pages().stream().map(Page::note)
                .filter(note -> note.platform() == platform && note.project().equalsIgnoreCase(projectId)).findFirst();
    }

    private static String pathOf(String name) {
        return FOLDER + '/' + fileName(name) + ENDING;
    }

    private static String nameOf(String path) {
        return path.substring(path.lastIndexOf('/') + 1, path.length() - ENDING.length());
    }

    /** {@return the name without what no file name may hold} */
    private static String fileName(String name) {
        return name.replaceAll("[\\\\/:*?\"<>|\\p{Cntrl}]", "_");
    }
}
