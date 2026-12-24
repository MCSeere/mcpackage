---
name: Module Boundaries
description: Which types each MCPackage module may reference and how the modules depend on each other.
tags:
  - agents/domain
  - area/architecture
related:
  - "[[permission-nodes]]"
  - "[[0006-shared-code-from-mclibs]]"
source-paths:
  - api/
  - common/
  - tools/
  - bukkit/
  - platforms/
updated: 2026-12-24
---

# Module Boundaries

* `api`, `common` and `tools` are pure Java. No Bukkit, Paper, Spigot, Folia or MCAgents
  type may appear in them.
* `tools` implements the MCLibs `AgentTool` contract. The server side supplies what a tool
  needs from the server through `PackageToolPort` (caller permission, installed plugin
  names) and reaches everything else through `MCPackageProvider`.
* `common/MCPackageProvider` is the API file: at most one guard and one call per function,
  no loop, stream, lock or static instance. `MCPackageProviderTest` reads its source.
  `MCPackageLifecycle` registers it with Bukkit's `ServicesManager`. It holds a supplier of
  `common/service/PackageServices`, so it stays valid across `/package reload`.
* `bukkit` compiles against `spigot-api` only. `MCPackageLifecycle` registers the tools with
  the MCLibs `AgentService` that MCAgents provides, and only when it runs (`softdepend`).
  Threading differences between servers are behind the MCLibs `PlatformScheduler`.
* `common` reads JSON with the MCLibs `Json`; Gson is `compileOnly` because every server ships it.
* MCLibs (`io.github.mcengine:plugin-libs-*`) is `compileOnly` and `depend` in
  `plugin.yml`: the server loads it once for every plugin. `common` uses its central
  client, HTTP, JSON, version comparison and the GitHub and GitLab clients, `tools` its agent contract, `bukkit` its scheduler, `agents` settings and agent
  lookup. Nothing is shaded: [[0006-shared-code-from-mclibs]].
* The convention plugin gives `bukkit` the `api` and `common` modules, and bundles every
  module into `platforms:engine`.
* `tools` and `platforms:engine` are never published. Publishing `tools` would leak an
  unresolvable coordinate into the `bukkit` POM, which is why `bukkit` takes it
  `compileOnly`.
* `platforms:engine` holds only `plugin.yml`, `config.yml` and `PaperServerTypeTest`, which
  needs the Folia API on its classpath; no module names a Folia type.
