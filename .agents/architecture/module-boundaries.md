---
name: Module Boundaries
description: Which types each MCPackage module may reference and how the modules depend on each other.
tags:
  - agents/domain
  - area/architecture
related:
  - "[[permission-nodes]]"
source-paths:
  - api/
  - common/
  - tools/
  - bukkit/
  - platforms/
updated: 2026-12-22
---

# Module Boundaries

* `api`, `common` and `tools` are pure Java. No Bukkit, Paper, Spigot, Folia or MCAgents
  type may appear in them.
* `tools` binds to MCAgents by reflection only. It is written against a local mirror of
  MCAgents' `AITool` contract and exposed through `MCAgentsToolAdapter` and a reflective
  proxy. The server side supplies what a tool needs through `PackageToolPort`.
* `bukkit` compiles against `spigot-api` only. It registers the tools with MCAgents through
  `bukkit/bridge/mcagents`, and only when MCAgents is present (`softdepend`).
* `common` reads JSON with Gson, `compileOnly` because every server ships it.
* MCLibs (`io.github.mcengine:plugin-libs-*`) is `compileOnly` and `depend` in
  `plugin.yml`: the server loads it once for every plugin. `common` uses its central
  client. Nothing is shaded.
* The convention plugin gives `bukkit` the `api` and `common` modules, and bundles every
  module into `platforms:engine`.
* `tools` and `platforms:engine` are never published. Publishing `tools` would leak an
  unresolvable coordinate into the `bukkit` POM, which is why `bukkit` takes it
  `compileOnly`.
* Folia types appear only in `platforms:engine`, which compiles against `folia-api` and
  picks the `PlatformSupport` when the plugin enables.
