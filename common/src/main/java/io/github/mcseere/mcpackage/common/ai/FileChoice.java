package io.github.mcseere.mcpackage.common.ai;

import java.util.List;

/**
 * One package the AI is asked to choose a file for.
 *
 * @param project       The platform and project, as a person reads it.
 * @param version       The version being downloaded.
 * @param installedFile The file name the server runs now; empty for a new install.
 * @param files         The files to choose from.
 */
public record FileChoice(String project, String version, String installedFile, List<String> files) {

    /**
     * Copies the list and normalizes the text fields.
     */
    public FileChoice {
        project = (project == null) ? "" : project;
        version = (version == null) ? "" : version;
        installedFile = (installedFile == null) ? "" : installedFile;
        files = List.copyOf(files);
    }

    /**
     * Finds the listed file a name stands for, ignoring case.
     *
     * @param name The name the AI answered with.
     * @return The listed name, or empty when none matches.
     */
    String match(String name) {
        String wanted = (name == null) ? "" : name.strip();
        if (wanted.isEmpty()) {
            return "";
        }
        for (String file : this.files) {
            if (file.equals(wanted)) {
                return file;
            }
        }
        for (String file : this.files) {
            if (file.equalsIgnoreCase(wanted)) {
                return file;
            }
        }
        return "";
    }
}
