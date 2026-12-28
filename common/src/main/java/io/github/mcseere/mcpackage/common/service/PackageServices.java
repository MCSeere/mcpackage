package io.github.mcseere.mcpackage.common.service;

/**
 * The services built from one reading of the settings. The server swaps the
 * whole set on a reload, so a run in flight finishes on the set it started with.
 *
 * @param platforms Questions to one platform.
 * @param search    Searches across platforms.
 * @param install   Installs one package.
 * @param uninstall Uninstalls one recorded package.
 * @param update    Updates the recorded packages.
 * @param records   Reads and writes the installed package records.
 * @param notes     Saves the versions a person names.
 * @param log       Writes what each operation did to the log.
 */
public record PackageServices(PlatformQueries platforms, SearchService search, InstallService install,
                              UninstallService uninstall, UpdateService update, RecordService records,
                              NoteService notes, PackageLog log) {
}
