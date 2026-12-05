---
name: 2026-11-13 Disabled By Default
description: Task record for shipping MCPackage switched off (enable false) by default, so a server owner configures storage before it first runs, through release 0.11.1.
tags:
  - agents/history
  - area/tasks
date: 2026-11-13
---

# 2026-11-13 Disabled By Default

**Status:** done

*Opened on project version 0.11.0; closed on 0.11.1.*

## Goal

A fresh install does nothing until the server owner has set up `config.yml`, including
`database.type` and the central server, so the plugin never starts against a store nobody
chose. Every MCPlugins plugin follows the same rule.

## Objective

* Every platform `config.yml` (engine, spigotmc, papermc, foliamc) ships `enable: false`.
* A config with no `enable` key is read as `false` too.
* While `enable` is `false` the plugin logs one warning and disables itself, with no error,
  no command and no runtime. Staged jar swaps from an earlier run still apply in `onLoad`.
* Existing servers keep their own `config.yml`, so an installed `enable: true` is untouched.
* `wiki/configuration.md` shows the new default.
* `./gradlew build` passes; Publish and Release are green on 0.11.1.

## Decisions taken while the owner was away

| Question | Choice |
|---|---|
| Missing `enable` key | Read as `false`, matching the shipped default. |
| `onLoad` jar swaps | Left running: they only finish what an enabled run staged. |
| Version | `0.11.1`: a default changes, nothing breaks for an installed server. |

## Tasks

| # | Title | Branch | PR |
|---|---|---|---|
| 1 | Record the plan | `plan/disabled-default` | #50 |
| 2 | Ship the plugin disabled | `fix/disabled-default` | #51 |
| 3 | Release 0.11.1 | `release/0.11.1` | #52 |

## Progress

### Task 1 — plan/disabled-default

Record opened. Nothing built yet.

### Task 2 — fix/disabled-default

* All four platform `config.yml` ship `enable: false`, with a comment to set up `database`
  and `central_server` first.
* `AbstractMCPackagePlugin#onEnable` reads a missing `enable` key as `false`.
* `wiki/configuration.md` shows `false` as the default.

### Task 3 — release/0.11.1

`project-version` 0.11.1, `wiki/logs/0/11/1/CHANGELOG.md`, record closed.
