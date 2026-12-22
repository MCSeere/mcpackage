---
name: 2026-12-22 Optimize Plugin
description: Task record for building MCPackage with build-logic 0.3.0 from one platform module, sharing code through MCLibs and giving each class one job; closes with release 0.12.0.
tags:
  - agents/history
  - area/build
date: 2026-12-22
---

# Optimize Plugin

**Status:** done, merged through release 0.12.0

## Goal

Less code to maintain with the same behaviour: the build comes from the convention plugin, one platform module is left, code other MCEngine family plugins also carry comes from the MCLibs plugin, and each class has one job.

## Tasks

| # | Title | Branch | Scope |
|---|---|---|---|
| 1 | Build with the convention plugin only | `build/convention-plugin` | Gradle files, `platforms/` |
| 2 | Share code through MCLibs and split mixed classes | `refactor/single-responsibility` | `common`, `tools`, `bukkit`, `platforms/engine` |
| 3 | Keep commands off the game thread, recognize Paper and apply updates at shutdown | `fix/command-threading`, `fix/shutdown-swap` | `common/service`, `tools`, `bukkit` |
| 4 | Release 0.12.0 | `release/0.12.0` | version, changelog, human and agent docs |

## Progress

### Task 1: build/convention-plugin

- `io.github.mcengine.build-logic` 0.3.0 comes from the Gradle Plugin Portal and supplies the dependencies, `plugin.yml` expansion and the shaded jar that each module configured before.
- `platforms/spigotmc`, `platforms/papermc` and `platforms/foliamc` are gone: only the engine jar was ever shipped. Their schedulers are now `BukkitPlatformSupport` in `bukkit` and `FoliaPlatformSupport` in `platforms/engine`.
- `exportJar` and `ENGINE_PLUGIN_JAR_PATH` are gone; the GitHub release ships the jar.
- `./gradlew build` passes. The engine jar has the same `plugin.yml` and `config.yml` as before, and the same classes apart from the removed entry points and the renamed schedulers.

### Task 2: refactor/single-responsibility

- The twenty-five tool classes are five, one per operation, built from one table in `PackageTools`. `ToolContractTest` compares each name, node, category, description and schema with a snapshot taken from the old classes.
- `Json` reads and writes with the server's Gson; `JsonNode` is unchanged for its callers.
- `UpdateService` keeps the run; `RecordSync`, `UpdateCheck` and `UpdateApplier` do its three steps. `HangarAuth` holds the Hangar sign-in.
- The agent contract, `agents` settings, schedulers and central client come from MCLibs: [[0006-shared-code-from-mclibs]]. `CentralPackageStates` now refuses a base URL that is not HTTP when the plugin starts, and treats a redirect as a refusal.
- `MCPackagePlugin` in `bukkit` is the only plugin class; `platforms/engine` holds resources.
- `agents.model`, the key from before the modalities, is no longer read.

### Task 3: fix/command-threading and fix/shutdown-swap

- `InstallService.install` and `UpdateService.update` read the records on the calling thread, which blocked the game thread on the central server. Both now start on a pool thread, as uninstalling already did, and `ToolAccess` runs every tool body there.
- Current Paper no longer has `com.destroystokyo.paper.PaperConfig`, so the AI was told a Paper server is Spigot. `ServerType` looks for a class of Paper's public API instead.
- `UpdateFolderSwap.preload` read a jar that does not exist, so the descriptor parser was never loaded and the swap at shutdown failed with `NoClassDefFoundError`: updates needed a second restart. It now reads MCPackage's own jar; a test closes the class loader and then swaps.

### Task 4: release/0.12.0

- `project-version` is 0.12.0, with `wiki/logs/0/12/0/CHANGELOG.md`. A minor version while the major is 0: the plugin needs MCLibs, and library classes are gone.
- `./gradlew build` passes. Not run on a live server.
