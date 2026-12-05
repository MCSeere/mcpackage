---
name: 2026-11-08 Static Jar Names
description: Task record for static, version-free jar names, MCPackage's own update folder with a swap on load and shutdown, and syncing records with the version read from each jar, through release 0.8.0.
tags:
  - agents/history
  - area/tasks
date: 2026-11-08
---

# 2026-11-08 Static Jar Names

**Status:** done

## Goal

A plugin's jar keeps one name across versions (`MCAgents.jar`, not `MCAgents-6.8.1.jar`),
so the state record, not the file name, is the only source of which version is
installed. Updates are staged in `plugins/MCPackage/update/` and swapped in by MCPackage
itself, and a jar replaced by hand is noticed before an update check.

## Objective

* Every download MCPackage names itself gets a static name: the `name:` in the jar's
  `plugin.yml` / `paper-plugin.yml`, or, when the jar has none, the platform's file name
  with its version stripped (`Econ-2.0.1.jar` → `Econ.jar`).
* `/package update` stages into `plugins/MCPackage/update/` under that static name.
* On `onLoad()` and again from a shutdown hook after the server stops, MCPackage moves
  every staged `.jar` into `plugins/` (replacing a jar of the same name), removes any
  other jar in `plugins/` declaring the same plugin name (the old versioned file), and
  deletes the staged copy. A locked or unwritable file is logged and left staged for the
  next pass. This lives in `bukkit`, not `common`.
* `JarDescriptorReader` reads a local jar by `Path` (try-with-resources `ZipFile`), and
  the descriptor parser reads the scalar `name:` and `version:` keys.
* Before phase 1 of `/package update`, each record whose jar is in `plugins/` is
  compared with the jar's own `version:`; a mismatch (a hand-replaced jar) rewrites the
  record to the jar's version first, and the report says so. A jar with an update
  already staged is left alone.
* `common` stays free of Bukkit types. `./gradlew build` passes; Publish and Release green.

## Decisions

The owner was away and asked for the recommended option at every fork.

* **Name source.** The descriptor's `name:` comes first, because it is the same for every
  version and every server build (`LuckPerms-Bukkit-5.4.jar` → `LuckPerms.jar`);
  stripping the version from the file name is the fallback the request describes.
* **Old versioned jars.** An update of a record still named `Econ-1.0.jar` stages
  `Econ.jar`; the swap deletes the other jar declaring the same plugin name, since Bukkit
  refuses to load two jars with one name. The record's `fileName` becomes the static one.
* **When the swap runs.** Bukkit opens every plugin jar before any `onLoad()`, so a swap
  in `onLoad()` alone could replace files the server already holds open (and Windows
  locks them). The swap therefore also runs from a JVM shutdown hook, after plugins are
  disabled, and `onLoad()` catches anything left after a crash. Either way the new jar
  runs from the next start.
* **Sync scope.** Only `/package update` syncs records (install already skips a recorded
  project). The synced `versionId` is the jar's version, so `isNewer()` compares numbers.
* Release as **0.8.0**.

## Tasks

| # | Title | Branch | Files / areas | PR |
|---|---|---|---|---|
| 1 | Plan and task record | `plan/static-jar-names` | `.agents/memory/` | #34 |
| 2 | Read name and version from a local jar | `feat/jar-version-reader` | `common/descriptor` | #35 |
| 3 | Static jar names | `feat/static-jar-names` | `JarFiles`, `AbstractHttpProvider`, `UpdateService`, wiki | #36 |
| 4 | MCPackage's own update folder and swap | `feat/update-folder` | `bukkit` (`UpdateFolderSwap`, plugin, runtime), wiki | #37 |
| 5 | Sync records with the jar's version | `feat/jar-version-sync` | `UpdateService`, `UpdateReport`, wiki | #38 |
| 6 | Release 0.8.0 | `release/0.8.0` | `gradle.properties`, `wiki/logs/0/8/0/` | #39 |

## Progress

### Task 1 — plan/static-jar-names

Wrote this record.

### Task 2 — feat/jar-version-reader

`YamlLines.topLevelScalar`; `PluginDescriptorParser.name(text)` / `version(text)`;
`JarDescriptorReader.read(Path)` (try-with-resources `ZipFile`, `paper-plugin.yml` then
`plugin.yml`, empty on a missing, locked or broken file) plus `version(Path)` and
`name(Path)`. Tests in `DescriptorParserTest`.

### Task 3 — feat/static-jar-names

`JarFiles.staticName(bytes, suggested, fallback)` (descriptor `name:` first, else
`stripVersion`) and `JarFiles.stripVersion` (cut from the first `-`/`_` part starting with a
digit or `v` + digit). `AbstractHttpProvider#download` uses it whenever no file name is
passed; the fallback is the project id without a version. `UpdateService` passes null and
records the written (static) name, noting a rename. Tests: `JarFilesTest`, and
`ProviderTest`/`ServiceTest` expect static names. Wiki: commands, configuration.

### Task 4 — feat/update-folder

`MCPackageRuntime` stages updates in `{data}/update` (`UPDATE_FOLDER`), not
`Server#getUpdateFolderFile()`. New `bukkit.update.UpdateFolderSwap` (java.nio only, no
lambdas; `preload()` loads its classes): per staged jar, delete other `plugins/` jars with
the same descriptor `name:` (skip the move if one can't be deleted), then move in with
REPLACE_EXISTING (atomic where possible); failures are logged and left staged.
`AbstractMCPackagePlugin#onLoad` runs it and arms one JVM shutdown hook (guarded by the
`mcseere.mcpackage.swapHook` system property). Bukkit tests now see `common`. Test:
`UpdateFolderSwapTest`. Wiki: commands, configuration (folders table).

### Task 5 — feat/jar-version-sync

`UpdateService` gained a constructor taking `pluginsDirectory` (older ones pass null = no
sync). Before phase 1, `sync(record)` reads `plugins/{fileName}` with
`JarDescriptorReader.version`; on a difference (`VersionComparator.same` false) it writes
the record with the jar's version as both `version` and `versionId`, and the entry
message starts with the note. Skipped when the jar is missing/unreadable or an update is
staged under that name. Runs in `check` mode too. `MCPackageRuntime` passes `plugins/`.
Tests: hand-replaced jar synced, staged update left alone. Wiki: commands.

### Task 6 — release/0.8.0

`project-version` → 0.8.0, `wiki/logs/0/8/0/CHANGELOG.md`, and the PR column. Record
closed.
