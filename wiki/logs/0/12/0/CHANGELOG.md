# Changelog — 0.12.0

**Released:** 2026-12-22

A smaller MCPackage with the same commands and tools. The code it shared with other
MCEngine family plugins now comes from the MCLibs plugin, and MCPackage talks to MCAgents
through a typed interface instead of reflection.

## Changed

- MCPackage needs the MCLibs plugin. The AI tools need MCAgents 7.0.0 or newer; without
  MCAgents the commands work as before.
- With `database.type: central`, a `central_server.url` that does not start with `http://`
  or `https://` now stops MCPackage when it starts, instead of failing on each command. A
  redirect from the central server is reported as a refusal.
- JSON is read and written with the server's Gson.
- The build uses `io.github.mcengine.build-logic` 0.3.0 from the Gradle Plugin Portal, and
  needs `GITHUB_ACTOR` and `GITHUB_TOKEN` for the MCLibs libraries.

## Removed

- The `agents.model` key of old `config.yml` files is no longer read. Use `agents.text`.
- From `mcpackage-bukkit`: `AbstractMCPackagePlugin`, `PlatformSupport`, `MCAgentsBridge`,
  `MCAgentsToolRegistrar`, `AgentsSettings` and `MCAgentsGlobal`. Use the MCLibs
  `PlatformScheduler`, `AgentService` and `AgentsSettings`.
- From `mcpackage-common`: `JsonReader`, `JsonWriter`, `JsonNode.isArray`,
  `RunReport.action`, `HttpCall.withHeader`, `ProviderRegistry.all`, and the constructors of
  `InstallService` and `UpdateService` without a file selector or a plugins folder.
- The `exportJar` task and `ENGINE_PLUGIN_JAR_PATH`. Download the jar from the GitHub
  release, or take it from `platforms/engine/build/libs/` after a build.

## Fixed

- `/package install`, `/package update` and the AI tools no longer wait for the central
  server on the game thread.
- Staged updates are applied when the server stops, as documented. The shutdown step failed
  before, so an update needed a second restart.
- The AI that chooses between a release's jars is told a Paper server runs Paper. Current
  Paper versions were reported as Spigot.

## Upgrading

1. Install MCLibs 0.1.0 or newer and, for the AI tools, MCAgents 7.0.0 or newer.
2. If `config.yml` still has `agents.model`, move its value to `agents.text`.
3. Replace the MCPackage jar and restart. If you update with `/package update`, restart
   twice: the old version may not apply the update when the server stops.

Package records, commands and permission nodes are unchanged.
