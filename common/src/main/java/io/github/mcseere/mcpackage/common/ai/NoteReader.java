package io.github.mcseere.mcpackage.common.ai;

import io.github.mcseere.mcpackage.api.model.PluginNote;
import io.github.mcseere.mcpackage.common.state.VersionNotes;

import java.util.List;
import java.util.concurrent.CompletableFuture;

/** Reads notes that a person or an agent wrote in their own words. */
@FunctionalInterface
public interface NoteReader {

    /**
     * Reads the version and the source of each plugin.
     *
     * @param pages The notes.
     * @return One note per page in the same order, with what the text says and nothing else. The future fails when
     *         no agent can be asked.
     */
    CompletableFuture<List<PluginNote>> read(List<VersionNotes.Page> pages);
}
