---
name: 2026-11-12 Tool Permissions
description: Task record for giving every MCPackage AI tool a permission node that MCAgents 6.9.0 filters a player's tool list by, released as 0.10.0.
tags:
  - agents/history
  - area/tasks
date: 2026-11-12
---

# 2026-11-12 Tool Permissions

**Status:** done

*Opened on project version 0.9.0; closed on 0.10.0.*

## Goal

A player never spends tokens on MCPackage tool definitions they cannot use. MCAgents 6.9.0
offers a player only the tools they are OP for or hold the node of, and checks the node
again when a tool runs; this plugin names the node of each of its tools.

## Objective

* `PluginTool#getPermission()` exists, defaulting to `mcseere.mcpackage.tool.<tool_name>`, and the
  MCAgents adapter answers `getPermission` with it.
* Tools that already guard their action with a node return that node instead.
* Every node is declared in the engine, spigotmc, papermc and foliamc `plugin.yml`.
* Older MCAgents versions keep working: they never ask for the node.
* `./gradlew build` passes; Publish and Release are green on 0.10.0.

## Nodes

| Tool | Node | Default |
|---|---|---|
| `mcpackage_<platform>_discovery` | `mcseere.mcpackage.search` | `op` |
| `mcpackage_<platform>_check_version` | `mcseere.mcpackage.search` | `op` |
| `mcpackage_<platform>_dependency` | `mcseere.mcpackage.search` | `op` |
| `mcpackage_<platform>_download` | `mcseere.mcpackage.install` | `op` |
| `mcpackage_<platform>_record` | `mcseere.mcpackage.install` | `op` |

## Decisions taken while the owner was away

| Question | Choice |
|---|---|
| Node names | `mcseere.mcpackage.tool.<tool_name>` for tools every player may use; an existing node for a tool that already had one. |
| Version | `0.10.0`: new nodes and a new default method, nothing breaks. |

## Tasks

| # | Title | Branch | PR |
|---|---|---|---|
| 1 | Record the plan | `plan/tool-permissions` | #44 |
| 2 | Name a permission node for every tool | `feat/tool-permissions` | #45 |
| 3 | Release 0.10.0 | `release/0.10.0` | #46 |

## Progress

### Task 1 — plan/tool-permissions

Record opened. Nothing built yet.

### Task 2 — feat/tool-permissions

* `PluginTool#getPermission()` defaults to `mcseere.mcpackage.tool.<tool_name>`; the MCAgents adapter
  answers `getPermission` with it.
* Every tool returns the node it already required (`mcseere.mcpackage.search` or `mcseere.mcpackage.install`), through `AbstractPlatformTool#getPermission`.
* The nodes were already declared in all four `plugin.yml`; nothing new to declare.
* `wiki/ai-tools.md` documents the nodes.

### Task 3 — release/0.10.0

`project-version` 0.10.0, `wiki/logs/0/10/0/CHANGELOG.md`, record closed.
