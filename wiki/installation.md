# Installation

## Requirements

* A SpigotMC, PaperMC or FoliaMC server on Minecraft 26.3, running Java 25.
* Optional: [MCAgents](https://github.com/MCPaimon/mcagents). With it, the agent writes
  each run's log entry and the twenty-five [AI tools](ai-tools.md) are registered. Without it,
  every command works the same.

## Install

1. Download `MCPackage-{version}.jar` from the repository's GitHub release.
2. Put it in `plugins/` and start the server once. `plugins/MCPackage/config.yml` is
   written.
3. Add any platform tokens you want to `config.yml` (see [Configuration](configuration.md))
   and run `/package reload`.
4. Grant `mcseere.mcpackage.*`, or the single nodes in [Commands](commands.md), to whoever
   should manage plugins. Operators hold them by default.

The same jar runs on every supported server: it detects Folia, then Paper, and falls back
to Spigot.

## Build from source

```
./gradlew build
```

The universal jar is `platforms/engine/build/libs/MCPackage-{version}.jar`; it is also
copied to `build/`. Set `ENGINE_PLUGIN_JAR_PATH` to a test server's `plugins` folder and
the build replaces the jar there too.

| Module | Holds |
|---|---|
| `api` | `IPlatformProvider`, the package models and the permission node names. |
| `common` | The five providers, HTTP and JSON, the state files, the search, install and update services, the run log. |
| `tools` | The twenty-five MCAgents tools and the reflective adapter. |
| `bukkit` | The shared plugin bootstrap, `/package`, the MCAgents bridge. |
| `platforms/{spigotmc,papermc,foliamc}` | Each server's scheduling support and entry point. |
| `platforms/engine` | The universal entry point; shades every module into one jar. |
