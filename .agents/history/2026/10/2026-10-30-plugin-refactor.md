---
name: 2026-10-30 Plugin Refactor
description: Task record for tightening MCPackage's command permissions and splitting its oversized classes, through release 0.6.0.
tags:
  - agents/history
  - area/tasks
date: 2026-10-30
---

# 2026-10-30 Plugin Refactor

**Status:** done — merged through release 0.6.0

## Goal

Every plugin on the network is easier to read and change, and every command a normal player
should not run is guarded by a declared node. For MCPackage: re-audit `/mcpackage` and the
AI tools against `mcseere.mcpackage.*`, then split the largest multi-responsibility classes
without changing behaviour, config keys, the `api` contract or messages.

## Objective

* Every node checked in code is declared, with description and default, in all four
  `plugin.yml` files, and the wildcard lists every node; a test proves it.
* Each subcommand handler and each AI tool checks its node; tab completion hides what the
  sender lacks.
* `Json`, `AbstractHttpProvider`, `PluginDescriptorParser`, `MCAgentsToolAdapter`,
  `SpigotMCProvider` and `InstallService` are split into single-responsibility classes.
* `./gradlew build` passes; the chain merges in order and Publish/Release are green.

## Decisions taken while the owner was away

| Question | Choice |
|---|---|
| Defaults | Every node stays `op`: each subcommand searches with the server's tokens, installs jars, replaces plugins or reloads config. |
| Command-level node | New `mcseere.mcpackage.command` (op), granted as a child by every subcommand node, so existing grants keep working. |
| Version | `0.6.0`: a new permission node is a new surface; no break. |

## Tasks

| # | Title | Branch | PR |
|---|---|---|---|
| 1 | Command permissions | `refactor/command-permissions` | #23 |
| 2 | Single-responsibility split | `refactor/single-responsibility` | #24 |
| 3 | Release | `release/0.6.0` | #25 |

## Progress

### Task 1 — refactor/command-permissions

* Audited `/mcpackage` (alias `/package`): help, search, install, update, reload. Each
  handler's node is checked in `PackageCommand` before it runs, `help` lists only held
  nodes, `PackageTabCompleter` hides unheld subcommands, and an unknown subcommand answers
  only a sender holding `help`. All 25 AI tools run `ToolAccess` with the same nodes
  (discovery, check-version, dependency → `search`; download, record → `install`), checked
  on the calling player's thread; offline or unknown callers are refused.
* Gap found and fixed: the command declared no `permission:`. Added
  `Permissions.COMMAND` (`mcseere.mcpackage.command`, op) to `api`, declared it in all four
  `plugin.yml`, made every subcommand node grant it, and added it to the wildcard.
* Added `PermissionDeclarationsTest` (bukkit) reading the four `plugin.yml` files; bukkit
  tests now see `api`.
* `wiki/commands.md` carries the node table.
* Next: task 2 splits the oversized classes.

### Task 2 — refactor/single-responsibility

* `common.json.Json` (415 lines) → `Json` (entry point), `JsonReader`, `JsonWriter`.
* `common.provider.AbstractHttpProvider` (375) → `AbstractHttpProvider` (settings, download
  flow, template), `ProviderRequests` (headers, status, JSON; reached as `http()`),
  `ProviderCalls` (argument and future helpers), `VersionFiles` (requested-file check).
* `SpigotMCProvider` → `SpigotMCProvider` (simple API) + `SpigotMCDownloads` (download
  page scraping).
* `common.descriptor.PluginDescriptorParser` → `PluginDescriptorParser`, `YamlLines`,
  `PaperServerDependencies`.
* `tools.MCAgentsToolAdapter` → `MCAgentsToolAdapter`, `ToolInvocationHandler`,
  `AccountReader`; `MCAgentsToolRegistrar` reuses `loadToolInterface` instead of its own
  lookup.
* `common.service.InstallService` → `InstallService`, `InstallTarget`, `PluginsFolder`.
* The command was already one class per subcommand (`command.sub.Handle*`); left as is.
* No `api` type, config key, message or behaviour changed; `./gradlew build` passes.
* Next: task 3 cuts release 0.6.0.

### Task 3 — release/0.6.0

* `project-version` 0.6.0 and `wiki/logs/0/6/0/CHANGELOG.md`; this record closed.
