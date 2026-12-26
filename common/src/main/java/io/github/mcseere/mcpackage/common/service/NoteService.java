package io.github.mcseere.mcpackage.common.service;

import io.github.mcseere.mcpackage.api.ProviderException;
import io.github.mcseere.mcpackage.api.ProviderException.Reason;
import io.github.mcseere.mcpackage.api.model.PluginNote;
import io.github.mcseere.mcpackage.common.Failures;
import io.github.mcseere.mcpackage.common.ai.NoteReader;
import io.github.mcseere.mcpackage.common.state.LatestVersion;
import io.github.mcseere.mcpackage.common.state.LatestVersions;
import io.github.mcseere.mcpackage.common.state.VersionNotes;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;

/**
 * Saves the versions a person names, and fills in what a note does not say: from the earlier note, from the database,
 * where another server may know the plugin, from the plugins folder, and from the agent.
 */
public final class NoteService {

    private final VersionNotes notes;
    private final LatestVersions latest;
    private final NoteReader reader;
    private final Path pluginsDirectory;

    /**
     * @param notes            The notes of this server.
     * @param latest           The newest versions all servers share.
     * @param reader           Reads notes in free words.
     * @param pluginsDirectory The server's plugins folder.
     */
    public NoteService(VersionNotes notes, LatestVersions latest, NoteReader reader, Path pluginsDirectory) {
        this.notes = notes;
        this.latest = latest;
        this.reader = reader;
        this.pluginsDirectory = pluginsDirectory;
    }

    /**
     * Saves the versions a person named, one note each.
     *
     * @param named The plugins with their versions.
     * @return A future with the notes as saved. One that is not {@link PluginNote#isComplete()} cannot be updated yet.
     */
    public CompletableFuture<List<PluginNote>> save(List<PluginNote> named) {
        return CompletableFuture.supplyAsync(() -> {
            if (named.stream().anyMatch(note -> note.name().isEmpty() || note.version().isEmpty())) {
                throw new ProviderException(Reason.INVALID_INPUT, "Every plugin needs a name and a version.");
            }
            Map<String, LatestVersion> known = this.latest.all();
            List<PluginNote> saved = new ArrayList<>();
            for (PluginNote note : named) {
                PluginNote filled = filled(this.notes.named(note.name()).map(note::filledFrom).orElse(note), known);
                this.notes.save(filled);
                saved.add(filled);
            }
            return saved;
        });
    }

    /**
     * Completes the notes that an update cannot work with yet, and saves those that are complete then. Blocks for the
     * files and the database, never for the agent.
     *
     * @return A future with a line for each note that is still not complete.
     */
    CompletableFuture<List<String>> complete() {
        Map<String, LatestVersion> known = this.latest.all();
        List<VersionNotes.Page> unclear = this.notes.pages().stream().filter(page -> !settle(page.note(), known)).toList();
        // Nothing is asked about a note whose version and source are readable: only its jar is missing.
        List<VersionNotes.Page> asked = unclear.stream()
                .filter(page -> page.note().version().isEmpty() || !page.note().hasSource()).toList();
        if (asked.isEmpty()) {
            return CompletableFuture.completedFuture(problems(unclear, known, ""));
        }
        return this.reader.read(asked).handle((read, failure) -> {
            for (int i = 0; failure == null && i < asked.size(); i++) {
                settle(asked.get(i).note().filledFrom(read.get(i)), known);
            }
            List<VersionNotes.Page> still = this.notes.pages().stream().filter(page -> !page.note().isComplete()).toList();
            return problems(still, known, failure == null ? "" : " (the agent was not asked: " + Failures.message(failure) + ")");
        });
    }

    private boolean settle(PluginNote note, Map<String, LatestVersion> known) {
        if (note.isComplete()) {
            return true;
        }
        PluginNote filled = filled(note, known);
        if (filled.isComplete()) {
            this.notes.save(filled);
        }
        return filled.isComplete();
    }

    private PluginNote filled(PluginNote note, Map<String, LatestVersion> known) {
        LatestVersion found = known.get(LatestVersions.key(note.name()));
        PluginNote filled = note.hasSource() || found == null ? note
                : note.filledFrom(PluginNote.of(note.name(), "", found.platform(), found.project()));
        if (!filled.jar().isEmpty()) {
            return filled;
        }
        List<Path> jars = InstalledPlugins.jarsNamed(note.name(), this.pluginsDirectory);
        return jars.isEmpty() ? filled : filled.withJar(jars.getFirst().getFileName().toString());
    }

    private List<String> problems(List<VersionNotes.Page> pages, Map<String, LatestVersion> known, String agent) {
        return pages.stream().map(page -> {
            PluginNote note = filled(page.note(), known);
            String missing = note.version().isEmpty() ? "its version is not known" + agent
                    : !note.hasSource() ? "its platform and project are not known" + agent
                    : "no jar in the plugins folder holds it";
            return note.name() + ": " + missing;
        }).toList();
    }
}
