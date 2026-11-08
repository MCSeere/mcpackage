package io.github.mcseere.mcpackage.common.ai;

import java.util.List;
import java.util.concurrent.CompletableFuture;

/**
 * Chooses which file of a release each package downloads.
 *
 * <p>Callers ask about every package of a run at once, so a whole update is
 * one request. The future never fails: a selector that cannot answer returns
 * {@link FileSelection#none(int, String)} with the reason, and the caller
 * falls back to its own pick.</p>
 */
@FunctionalInterface
public interface FileSelector {

    /**
     * Chooses a file for each package.
     *
     * @param choices The packages, each with the files to choose from.
     * @return A future completing with one entry per package; it never fails.
     */
    CompletableFuture<FileSelection> select(List<FileChoice> choices);

    /**
     * Gets a selector that never asks an AI.
     *
     * @param reason Why no AI is used, reported with each fallback.
     * @return The selector.
     */
    static FileSelector none(String reason) {
        return choices -> CompletableFuture.completedFuture(FileSelection.none(choices.size(), reason));
    }
}
