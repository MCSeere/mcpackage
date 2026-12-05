---
name: 2026-10-27 MCPackage Bootstrap
description: Task record for the initial MCPackage build, the agreed plan and one entry per task, through the first release.
tags:
  - agents/history
  - area/tasks
date: 2026-10-27
---

# 2026-10-27 MCPackage Bootstrap

**Status:** done — merged through release 0.1.0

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
| 1 | Task record | `chore/mcpackage-plan` | #1 |
| 2 | Gradle multi-project build | `build/gradle` | #2 |
| 3 | Publish and Release callers | `ci/workflow` | #3 |
| 4 | Platform providers in `api` and `common` | `feat/provider` | #4 |
| 5 | Twenty MCAgents tools | `feat/tools` | #5 |
| 6 | Bukkit plugin, `/mcpackage` command and logs | `feat/command` | #6 |
| 7 | Wiki and README | `docs/wiki` | #7 |
| 8 | Release | `release/0.1.0` | #8 |

## Progress

### Task 1 — chore/mcpackage-plan

* Added `.gitignore` (with `.agents/plans/` excluded), `.gitattributes`, `AGENTS.md`, the
  root and memory indexes, and this record.
* Next: task 2 adds the Gradle build at `project-version=0.0.0`.

### Task 2 — build/gradle

* Added the Gradle 9.5 wrapper, `gradle.properties` (`io.github.mcseere`, `MCSeere`,
  `mcpackage`, `project-version=0.0.0`, configuration cache, parallel, caching),
  `settings.gradle` with the eight modules, and every module's `build.gradle`.
* `api`, `common`, `bukkit` publish as `mcpackage-{module}`; `tools` and the platforms do
  not. The platform modules take every sibling `compileOnly`; `platforms:engine` takes
  them all `implementation` and shades `MCPackage-{version}.jar`, keeping only its own
  `plugin.yml` and `config.yml`.
* `./gradlew build` passes on the empty modules (Maven Central answered 429 twice first).

### Task 3 — ci/workflow

* Added `.github/workflows/publish.yml` and `release.yml`, thin callers of
  `MCEngine/actions` at `@master`. They follow the house rule rather than PROMPT.md's
  push/tag triggers: Publish runs only when a `release/{version}` pull request merges into
  `master` (or by hand on `master`) and fails when `{version}` is not the merged
  `project-version`; Release follows a successful Publish and attaches
  `platforms/engine/build/libs/MCPackage-{version}.jar`.
* Nothing runs on an ordinary pull request, so tasks 4–7 are verified by a local
  `./gradlew build`; the release task is where CI first runs.

### Task 4 — feat/provider

* `api`: `IPlatformProvider` (search, latest version, named version, dependencies,
  download), `ProviderException` with a `Reason`, and the models `PlatformType` (id,
  display name, default base URL, state file), `PackageInfo`, `PackageVersion`,
  `PackageFile`, `PackageDependency`/`DependencyKind`, `DownloadResult`,
  `ProviderSettings` (token masked in `toString`) and `InstalledPackage`.
* `common`: `GithubProvider`, `GitlabProvider`, `ModrinthProvider`, `HangarProvider` (API
  key exchanged for a cached JWT) and `SpigotMCProvider` (numeric author discovery, page
  scraping for the jar, dependencies from the jar's descriptor) on
  `AbstractHttpProvider`; a JDK-backed `HttpTransport`; an in-house `Json`; descriptor,
  README and jar dependency readers; `VersionComparator`; `JarFiles` (safe names, jar
  check, atomic write); `PackageStateStore` for the per-platform state files; the
  `SearchService`, `InstallService` and `UpdateService` with their `RunReport`s; and
  `RunLogWriter` for `logs/{date}.md`.
* 21 offline tests against a fake transport pass.
* Next: task 5 builds the twenty tools on `IPlatformProvider` and `InstallService`.

### Task 5 — feat/tools

* `tools`: `PluginTool`, `ToolCaller` (player and server callers), and
  `MCAgentsToolAdapter`, which proxies a tool as MCAgents'
  `io.github.mcpaimon.mcagents.tools.AITool` by reflection, so there is no compile
  dependency on MCAgents.
* The twenty `{Prefix}{Work}Tool` classes (GitHub, Gitlab, Modrinth, Hangar, SpigotMC ×
  Discovery, CheckVersion, Dependency, Download), each a `PluginTool` on one of four
  operation bases over `AbstractPlatformTool`. Tool names are
  `mcpackage_{platform}_{discovery|check_version|dependency|download}`, category
  `mcpackage`.
* Every tool checks a node first through `PackageToolPort.isAllowed`: discovery, version
  and dependency tools need `mcseere.mcpackage.search`, download tools
  `mcseere.mcpackage.install`. `Permissions` in `api` names every node once.
* Failures, rate limits included, come back as `Error:` answers; downloads install through
  the port and are logged.
* 6 tests pass. Next: task 6 implements the port, registrar and command in `bukkit`.

### Task 6 — feat/command

* `bukkit`: `AbstractMCPackagePlugin` (one bootstrap for every platform), `MCPackageRuntime`
  rebuilt whole on reload, `PackageConfig` (the central place tokens are read from),
  `PlatformSupport` (async executor plus a sender executor that is the player's region on
  Folia), the optional `MCAgentsBridge` (server caller, no tools, used to write log
  entries) and `MCAgentsToolRegistrar`, which registers all twenty tools when MCAgents
  runs, and `BukkitPackageToolPort`.
* `/mcpackage`, alias `/package`: `help`, `search [platform] <query>`,
  `install <platform> <project> [version]`, `update [check]` and `reload`. Every path
  checks its own `mcseere.mcpackage.*` node (all default `op`); work runs off the calling
  thread for any sender, including the console or an agent dispatching the command.
* `RunReporter` sends each report to its sender and appends it to
  `plugins/MCPackage/logs/{date}.md`; `AgentLogAuthor` has MCAgents write the entry and
  always keeps the plain report under it, falling back to the report alone.
* The SpigotMC, PaperMC and FoliaMC bootstraps and the engine entry point, each with
  `plugin.yml` (`softdepend: [MCAgents]`, the permission tree) and `config.yml`. The
  universal jar carries one `plugin.yml` and one `config.yml`; `./gradlew build` passes.

### Task 7 — docs/wiki

* Rewrote `README.md` as an overview that matches what was built (the earlier text named
  Fabric and MCP, which the plugin does not use), keeping the license section.
* Added `wiki/installation.md`, `configuration.md`, `commands.md`, `platforms.md` and
  `ai-tools.md`, and `.agents/index/project-wiki-index.md`, routed from the root index.
* Fixed `exportJar` to replace a test server's earlier `MCPackage-*.jar`: it compared the
  lowercase project name case-sensitively.
* Next: the release task sets `project-version=0.1.0` and writes the changelog.

### Task 8 — release/0.1.0

* Set `project-version=0.1.0` and added `wiki/logs/0/1/0/CHANGELOG.md`, the release notes
  the shared Release workflow attaches.
* Filled the PR column. The chain merges in order #1 to #8; merging #8 runs Publish,
  which tags `v0.1.0`, then Release, which attaches `MCPackage-0.1.0.jar`.
