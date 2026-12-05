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
updated: 2026-12-05
---

# Module Boundaries

* `api`, `common` and `tools` are pure Java. No Bukkit, Paper, Spigot, Folia or MCAgents
  type may appear in them.
* `tools` binds to MCAgents by reflection only. It is written against a local mirror of
  MCAgents' `AITool` contract and exposed through `MCAgentsToolAdapter` and a reflective
  proxy. The server side supplies what a tool needs through `PackageToolPort`.
* `bukkit` compiles against `spigot-api` only. It registers the tools with MCAgents through
  `bukkit/bridge/mcagents`, and only when MCAgents is present (`softdepend`).
* `bukkit` and the three platform modules declare their sibling modules `compileOnly`.
  `platforms:engine` is the one module that bundles everything with `implementation`.
* `tools` and the platform modules are never published. Publishing `tools` would leak an
  unresolvable coordinate into the `bukkit` POM, which is why `bukkit` takes it
  `compileOnly`.
* Folia-specific calls live in `platforms:foliamc`. The engine compiles against
  `spigot-api` alone and picks the `PlatformSupport` by reflection at runtime.
