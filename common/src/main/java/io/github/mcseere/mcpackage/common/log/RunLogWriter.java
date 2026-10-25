package io.github.mcseere.mcpackage.common.log;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.ZonedDateTime;
import java.time.format.DateTimeFormatter;

/**
 * Appends run entries to a daily Markdown log, {@code logs/{yyyy-MM-dd}.md}.
 *
 * <p>Each day gets one file, headed when it is created, and each run one
 * section naming the time, the action and who ran it. Writes are serialized, so
 * two runs finishing together never interleave.</p>
 */
public final class RunLogWriter {

    /**
     * The time shown on each entry.
     */
    private static final DateTimeFormatter TIME = DateTimeFormatter.ofPattern("HH:mm:ss");

    /**
     * The directory holding the daily files.
     */
    private final Path directory;

    /**
     * The clock dates and times are read from.
     */
    private final Clock clock;

    /**
     * Builds the writer.
     *
     * @param directory The directory holding the daily files.
     * @param clock     The clock dates and times are read from.
     */
    public RunLogWriter(Path directory, Clock clock) {
        this.directory = directory;
        this.clock = clock;
    }

    /**
     * Gets the file a day's entries go to.
     *
     * @param date The day.
     * @return The file.
     */
    public Path fileFor(LocalDate date) {
        return this.directory.resolve(date + ".md");
    }

    /**
     * Appends one entry to today's file.
     *
     * @param action What ran, such as {@code update}.
     * @param sender Who ran it.
     * @param body   The entry's Markdown body.
     * @return The file written to.
     * @throws IOException When the file cannot be written.
     */
    public synchronized Path append(String action, String sender, String body) throws IOException {
        ZonedDateTime now = ZonedDateTime.now(this.clock);
        Path file = fileFor(now.toLocalDate());
        Files.createDirectories(this.directory);
        StringBuilder entry = new StringBuilder();
        if (!Files.exists(file)) {
            entry.append("# MCPackage log — ").append(now.toLocalDate()).append('\n');
        }
        LocalTime time = now.toLocalTime();
        entry.append("\n## ").append(TIME.format(time)).append(" — ").append(action)
                .append(" (by ").append(sender).append(")\n\n")
                .append(body.strip()).append('\n');
        Files.writeString(file, entry, StandardCharsets.UTF_8, StandardOpenOption.CREATE, StandardOpenOption.APPEND);
        return file;
    }
}
