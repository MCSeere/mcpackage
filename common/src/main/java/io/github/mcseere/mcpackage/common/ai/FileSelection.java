package io.github.mcseere.mcpackage.common.ai;

import java.util.Collections;
import java.util.List;

/**
 * What the AI chose for each package of one request.
 *
 * @param files One entry per {@link FileChoice}, in the same order: the chosen
 *              file, or empty where the AI chose nothing usable.
 * @param note  Why the AI was not used or answered nothing usable; empty when it answered.
 */
public record FileSelection(List<String> files, String note) {

    /**
     * Copies the list and normalizes the note.
     */
    public FileSelection {
        files = List.copyOf(files);
        note = (note == null) ? "" : note;
    }

    /**
     * Builds the selection of a request the AI did not answer.
     *
     * @param count How many packages were asked about.
     * @param note  Why.
     * @return A selection with no file chosen.
     */
    public static FileSelection none(int count, String note) {
        return new FileSelection(Collections.nCopies(count, ""), note);
    }

    /**
     * Gets the file chosen for one package.
     *
     * @param index The package's position in the request.
     * @return The file, or empty when none was chosen.
     */
    public String file(int index) {
        return (index >= 0 && index < this.files.size()) ? this.files.get(index) : "";
    }
}
