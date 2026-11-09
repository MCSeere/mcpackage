package io.github.mcseere.mcpackage.common.state;

import io.github.mcseere.mcpackage.api.model.InstalledPackage;
import io.github.mcseere.mcpackage.api.model.PlatformType;
import io.github.mcseere.mcpackage.common.json.Json;
import io.github.mcseere.mcpackage.common.json.JsonNode;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * Reads and writes the state files, one per platform ({@code github.json},
 * {@code gitlab.json}, {@code modrinth.json}, {@code spigotmc.json} and
 * {@code papermc.json}).
 *
 * <p>Each file records only what MCPackage installed from that platform: the
 * project, the version, the jar's file name and when it was written. Nothing
 * else is kept there, and no token ever is. Writes go to a temporary file that
 * is moved into place, so a crash never leaves a half-written state file.</p>
 *
 * <p>A file that cannot be read is reported, never overwritten, so a corrupt
 * record is left for an operator to fix rather than silently emptied.</p>
 */
public final class PackageStateStore implements PackageStates {

    /**
     * The top-level member holding the records.
     */
    private static final String PACKAGES = "packages";

    /**
     * The directory holding the state files.
     */
    private final Path directory;

    /**
     * Builds the store.
     *
     * @param directory The directory holding the state files.
     */
    public PackageStateStore(Path directory) {
        this.directory = directory;
    }

    /**
     * Reads one platform's records.
     *
     * @param platform The platform.
     * @return The records; empty when the file does not exist yet.
     * @throws IllegalStateException When the file exists but cannot be read.
     */
    @Override
    public synchronized List<InstalledPackage> load(PlatformType platform) {
        Path file = this.directory.resolve(platform.stateFile());
        if (!Files.exists(file)) {
            return List.of();
        }
        try {
            JsonNode json = Json.parse(Files.readString(file, StandardCharsets.UTF_8));
            List<InstalledPackage> records = new ArrayList<>();
            for (JsonNode entry : json.get(PACKAGES).elements()) {
                records.add(new InstalledPackage(platform, entry.get("projectId").text(), entry.get("versionId").text(),
                        entry.get("version").text(), entry.get("fileName").text(), entry.get("installedAt").text()));
            }
            return List.copyOf(records);
        } catch (IOException | IllegalArgumentException e) {
            throw new IllegalStateException("Could not read " + file.getFileName() + ": " + e.getMessage(), e);
        }
    }

    /**
     * Reads every platform's records.
     *
     * @return The records, platform by platform.
     * @throws IllegalStateException When a file exists but cannot be read.
     */
    @Override
    public synchronized List<InstalledPackage> all() {
        List<InstalledPackage> records = new ArrayList<>();
        for (PlatformType platform : PlatformType.values()) {
            records.addAll(load(platform));
        }
        return List.copyOf(records);
    }

    /**
     * Finds the record of one project.
     *
     * @param platform  The platform.
     * @param projectId The project, compared ignoring case.
     * @return The record, or empty when the project is not recorded.
     */
    @Override
    public synchronized Optional<InstalledPackage> find(PlatformType platform, String projectId) {
        return load(platform).stream().filter(p -> p.projectId().equalsIgnoreCase(projectId)).findFirst();
    }

    /**
     * Writes a record, replacing any earlier one of the same project.
     *
     * @param record The record.
     * @throws UncheckedIOException When the file cannot be written.
     */
    @Override
    public synchronized void record(InstalledPackage record) {
        List<InstalledPackage> records = new ArrayList<>(load(record.platform()));
        records.removeIf(p -> p.projectId().equalsIgnoreCase(record.projectId()));
        records.add(record);
        save(record.platform(), records);
    }

    /**
     * Removes the record of one project, rewriting its platform's file only when one was there.
     *
     * @param platform  The platform.
     * @param projectId The project, compared ignoring case.
     * @throws UncheckedIOException When the file cannot be written.
     */
    @Override
    public synchronized void remove(PlatformType platform, String projectId) {
        List<InstalledPackage> records = new ArrayList<>(load(platform));
        if (records.removeIf(p -> p.projectId().equalsIgnoreCase(projectId))) {
            save(platform, records);
        }
    }

    /**
     * Writes one platform's records in full.
     *
     * @param platform The platform.
     * @param records  Its records.
     */
    private void save(PlatformType platform, List<InstalledPackage> records) {
        List<Map<String, Object>> entries = new ArrayList<>();
        for (InstalledPackage p : records) {
            Map<String, Object> entry = new LinkedHashMap<>();
            entry.put("projectId", p.projectId());
            entry.put("versionId", p.versionId());
            entry.put("version", p.version());
            entry.put("fileName", p.fileName());
            entry.put("installedAt", p.installedAt());
            entries.add(entry);
        }
        write(platform, Json.writePretty(Map.of(PACKAGES, entries)));
    }

    /**
     * Replaces one platform's file atomically.
     *
     * @param platform The platform.
     * @param content  The new contents.
     */
    private void write(PlatformType platform, String content) {
        Path file = this.directory.resolve(platform.stateFile());
        try {
            Files.createDirectories(this.directory);
            Path temp = Files.createTempFile(this.directory, "." + platform.id() + "-", ".tmp");
            Files.writeString(temp, content, StandardCharsets.UTF_8);
            try {
                Files.move(temp, file, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
            } catch (AtomicMoveNotSupportedException e) {
                Files.move(temp, file, StandardCopyOption.REPLACE_EXISTING);
            }
        } catch (IOException e) {
            throw new UncheckedIOException("Could not write " + file.getFileName(), e);
        }
    }
}
