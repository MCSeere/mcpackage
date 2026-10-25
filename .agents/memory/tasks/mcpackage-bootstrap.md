---
name: mcpackage-bootstrap
description: Task record for the initial MCPackage build — the agreed plan and one entry per task, through the first release.
---

# MCPackage bootstrap

**Status:** in progress

## Goal

An AI-powered package manager and updater for SpigotMC, PaperMC and FoliaMC servers,
covering GitHub, GitLab, Modrinth, Hangar and SpigotMC, with every operation exposed to
MCAgents as a tool.

## Objective

* `./gradlew build` passes on the multi-project build.
* Twenty `{Prefix}{Work}Tool` classes registered with MCAgents by reflection when it is
  installed.
* `/mcpackage` (alias `/package`) with `search` and `update`, every subcommand gated by a
  node under `mcseere.mcpackage`; each run reports to its sender and appends to
  `plugins/MCPackage/logs/{date}.md`, written by the agent when MCAgents is present.
* Thin Publish/Release callers of the shared workflows; the first release published.

## Decisions taken while the owner was away

| Question | Choice |
|---|---|
| First version | `0.1.0`; `0.0.0` until the release task. |
| Workflow triggers | The house rule: Publish on a merged `release/{version}` PR, Release after Publish. |
| Platform module scopes | `compileOnly` on `api`, `common`, `bukkit`, `tools`; the engine jar is the only distributable. |
| What `update` checks | The per-platform state files the README describes; an `install` subcommand creates records without the AI. |
| Where jars land | New installs in `plugins/`; updates in the server's update folder under the same file name, applied on restart. |
| Permission nodes | `mcseere.mcpackage.{help,search,update,install,reload}`, default `op`, wildcard `mcseere.mcpackage.*`. |
| JSON | A small parser in `common`, so no library is shaded. |

## Tasks

| # | Title | Branch | PR |
|---|---|---|---|
| 1 | Task record | `chore/mcpackage-plan` | |
| 2 | Gradle multi-project build | `build/gradle` | |
| 3 | Publish and Release callers | `ci/workflow` | |
| 4 | Platform providers in `api` and `common` | `feat/provider` | |
| 5 | Twenty MCAgents tools | `feat/tools` | |
| 6 | Bukkit plugin, `/mcpackage` command and logs | `feat/command` | |
| 7 | Wiki and README | `docs/wiki` | |
| 8 | Release | `release/0.1.0` | |

## Progress

### Task 1 — chore/mcpackage-plan

* Added `.gitignore` (with `.agents/plans/` excluded), `.gitattributes`, `AGENTS.md`, the
  root and memory indexes, and this record.
* Next: task 2 adds the Gradle build at `project-version=0.0.0`.
