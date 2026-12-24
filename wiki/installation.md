# Installation

## Requirements

* A SpigotMC, PaperMC or FoliaMC server on Minecraft 26.3 or 26.4, running Java 25.
* [MCLibs](https://github.com/MCEngine/plugin-libs) 0.4.0 or newer, which holds the code
  MCEngine family plugins share.
* Optional: [MCAgents](https://github.com/MCPaimon/mcagents) 7.0.0 or newer. With it, the
  twenty-five [AI tools](ai-tools.md) are registered. Without it,
  every command works the same.

## Install

1. Download `MCPackage-{version}.jar` from the repository's GitHub release.
2. Put it in `plugins/` next to MCLibs and start the server once. `plugins/MCPackage/config.yml` is
   written.
3. Add any platform tokens you want to `config.yml` (see [Configuration](configuration.md))
   and run `/package reload`.
4. Grant `mcseere.mcpackage.*`, or the single nodes in [Commands](commands.md), to whoever
   should manage plugins. Operators hold them by default.

The same jar runs on every supported server: MCLibs detects Folia and schedules
MCPackage's work to match.

## Build from source

Set `GITHUB_ACTOR` and `GITHUB_TOKEN` first: the MCLibs libraries come from GitHub
Packages, which needs a token with `read:packages`.

```
./gradlew build
```

The universal jar is `platforms/engine/build/libs/MCPackage-{version}.jar`.

| Module | Holds |
|---|---|
| `api` | `IPlatformProvider`, the package models and the permission node names. |
| `common` | The providers of the five platforms, the state files, the search, install and update services. |
| `tools` | The twenty-five AI tools. |
| `bukkit` | The plugin class, `/package` and everything else that touches the server. |
| `platforms/engine` | `plugin.yml` and `config.yml`; shades every module into one jar. |
