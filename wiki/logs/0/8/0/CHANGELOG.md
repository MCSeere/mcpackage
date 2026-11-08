# Changelog — 0.8.0

**Released:** 2026-11-08

A minor release. Jars keep one name across versions, updates are staged in MCPackage's
own folder and swapped in by MCPackage, and a jar replaced by hand is noticed before an
update check.

## Added

- `JarDescriptorReader.read(Path)`, `version(Path)` and `name(Path)` read a jar on disk;
  `PluginDescriptorParser.name` / `version` read the `name:` and `version:` scalars (#35).
- `UpdateFolderSwap` moves staged jars from `plugins/MCPackage/update/` into `plugins/`
  when MCPackage loads and from a shutdown hook after the server stops, removing the
  older jar that declares the same plugin; a locked file stays staged (#37).

## Changed

- Downloads are named after the plugin (`MCAgents.jar`), or the platform's file name
  with its version stripped when the jar declares no name; the state record alone says
  which version is installed (#36).
- `/package update` stages into `plugins/MCPackage/update/` instead of the server's
  `plugins/update/`, and moves a record with a versioned file name to the static one
  (#36, #37).
- `/package update` (and `check`) first compares each record with its jar's own
  `version:` and rewrites a record whose jar was replaced by hand (#38).

## Upgrading

Drop in the new jar. Plugins installed before 0.8.0 keep their versioned file names
until their next update, which stages the static name and removes the old file when it
is swapped in. Anything still in `plugins/update/` from before is applied by the server
as before.
