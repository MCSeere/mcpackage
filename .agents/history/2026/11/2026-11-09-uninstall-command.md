---
name: 2026-11-09 Uninstall Command
description: Task record for /package uninstall (record removed now, jar removed on restart) and the cross-platform check that never installs a plugin a second time from another platform, through release 0.9.0.
tags:
  - agents/history
  - area/tasks
date: 2026-11-09
---

# 2026-11-09 Uninstall Command

**Status:** done

## Goal

An operator can remove a plugin MCPackage installed with `/package uninstall`, and MCPackage
never installs a plugin that is already on the server, whichever platform (or hand) put it
there.

## Objective

* Neither existed in 0.8.0: install only skipped a project recorded on the **same** platform,
  and only refused a download whose file name was already in `plugins/`. There was no
  uninstall and `PackageStates` had no way to remove a record.
* **Cross-platform check.** After a download is staged, its descriptor `name:` is read. When a
  jar in `plugins/` declares the same plugin name (any file name, case ignored), the install is
  skipped: the report names the record that
  owns it (platform, project, version) or says it was installed by hand, the staged download
  is deleted and nothing is recorded. (Loaded plugins are not asked about: every loaded
  plugin's jar is in `plugins/`, and the existing predicate means "dependency present".) It covers `/package install` and the AI download tools,
  which share `InstallService`. A jar with no descriptor keeps the file-name check.
* **`/package uninstall <platform> <project>`**, permission `mcseere.mcpackage.uninstall`.
  The project must be recorded on that platform. Its record is removed, any update staged
  for it in `plugins/MCPackage/update/` is deleted, and a marker
  `plugins/MCPackage/uninstall/{fileName}` is written. The jar itself is deleted by the same
  passes that apply staged updates — the JVM shutdown hook after the server stops, and
  `onLoad()` on the next start — because Bukkit holds every plugin jar open while it runs. A
  locked file keeps its marker and is retried on the next pass.
* `PackageStates.remove(platform, projectId)` in both stores; the central store calls a new
  `DELETE /api/mcpackage/servers/{serverId}/packages?platform=&project_id=` on server-expressjs.
* `common` stays free of Bukkit types. `./gradlew build` passes; Publish and Release green.

## Decisions

The owner was away and asked for the recommended option at every fork.

* **Match on the plugin name, after the download.** Platforms name the same plugin
  differently (`luckperms` on Modrinth, `LuckPerms/LuckPerms` on GitHub), so comparing
  project ids would miss real duplicates and flag unrelated ones. The jar's own `name:` is
  what Bukkit refuses to load twice, so that is what is compared; the price is one download
  that is then thrown away.
* **Uninstall takes effect on restart**, like install and update, rather than deleting a jar
  the server has open (Windows refuses; Linux would leave the running plugin without its
  file).
* **The record goes first.** If removing it fails (central server unreachable), nothing else
  changes and the report says why.
* **No AI uninstall tool** — the request names a command only; the AI tools stay as they are.
* **Tab completion** offers platforms, then the projects recorded there when records are kept
  in files; with the central store it offers none, so typing never waits on the network.
* Release as **0.9.0**; server-expressjs ships the DELETE route as **0.4.0** first.

## Tasks

| # | Title | Branch | Files / areas | PR |
|---|---|---|---|---|
| 1 | Plan and task record | `plan/uninstall-command` | `.agents/memory/` | #40 |
| 2 | Never install a plugin twice | `feat/cross-platform-check` | `InstallService`, `PluginsFolder`, tests, wiki | #41 |
| 3 | `/package uninstall` | `feat/uninstall-command` | `PackageStates`, `UninstallService`, `bukkit` command, swap, `plugin.yml`, wiki | #42 |
| 4 | Release 0.9.0 | `release/0.9.0` | `gradle.properties`, `wiki/logs/0/9/0/` | #43 |

## Progress

### Task 1 — plan/uninstall-command

Wrote this record.

### Task 2 — feat/cross-platform-check

New `service.InstalledPlugins.duplicateOf(staged, plugins, store)`: reads the staged jar's
`name:`, scans `plugins/*.jar` for the same name (case ignored), and names the owner — the
record whose `fileName` matches ("from GitHub (Owner/econ 0.9)") or "by hand". `InstallService
#place` runs it before `PluginsFolder.moveIn`; a match deletes the staged file and returns a
skipped report (not a failure; the AI tool answer is not `Error:`). Tests: a GitHub-recorded jar
blocks a Modrinth install, a hand-placed jar blocks too. Wiki: commands, ai-tools.

### Task 3 — feat/uninstall-command

`PackageStates.remove(platform, projectId)`: the file store rewrites the platform file only
when a record matched (shared `save` helper); the central store sends
`DELETE ...packages?platform=&project_id=` with the recorded spelling (server-expressjs 0.4.0).
New `UninstallService` (async; record removed first, staged update discarded, marker
`{data}/uninstall/{fileName}` written only when the jar is in `plugins/`, odd file names left
for the operator; an unrecorded project names the platform that does record it) and
`UninstallReport`. Bukkit: `Permissions.UNINSTALL`, the node in all four `plugin.yml`,
`HandleUninstall` (completes recorded ids from file records only), `MCPackageRuntime.uninstall`
and `UNINSTALL_FOLDER`, `UpdateFolderSwap.removeUninstalled` run before `apply` on `onLoad()`
and in the shutdown hook. The duplicate-install note now says a jar with no record may be
waiting for a restart. Tests: `UninstallServiceTest`, `UpdateFolderSwapTest`,
`CentralPackageStatesTest`. Wiki: commands, configuration.

### Task 4 — release/0.9.0

`project-version` → 0.9.0, `wiki/logs/0/9/0/CHANGELOG.md`, and the PR column. Record
closed.
