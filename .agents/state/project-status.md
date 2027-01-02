---
name: Project Status
description: Current state of the mcpackage repository, including implemented capabilities, build and test health, and versions, as last verified.
tags:
  - agents/state
updated: 2027-01-02
---

# Project Status

> [!abstract] Snapshot
> `mcpackage` is at version 0.26.0. It is a plugin package manager for SpigotMC, PaperMC and FoliaMC, shipped as one universal jar, that searches, version-checks, resolves dependencies for and downloads plugin jars from GitHub, GitLab, Modrinth, Hangar and SpigotMC, and offers each operation to MCAgents as an AI tool.

## Implemented Capabilities

- Eight skills for developers of other plugins in `skills/`: complete
- `MCPackageProvider`, the API for other plugins, on the services manager: complete, see [[module-boundaries]]
- Five package platforms with one provider each: complete, see [[package-platforms]]
- `/mcpackage` command (alias `/package`) with one permission node per subcommand: complete, see [[permission-nodes]]
- AI tools offered through the MCLibs agent contract, each with a permission node: complete, see [[module-boundaries]]
- Versions of this server in text files, newest versions in the shared database: complete, see [[0011-version-files-and-newest-versions]]
- Tokens from the shared table of MCLibs, for a platform or one project: complete, see [[0012-tokens-and-files-in-mclibs]]
- MCPackage and MCLibs are recorded at every start (`BuiltInPlugins`), so an update covers them and an uninstall of them is refused.
- AI file choice, `/package uninstall` and the update folder swap: complete, see the history entries listed in [[history-index]]
- Publish and Release workflows: complete, see [[release-workflows]]
- `/mcpackage version check` and one check after every server start, through `PluginVersions` of MCLibs.
- `/mcpackage ask` and `/mcpackage chat`, and settings in the database of MCLibs: complete, see [[0010-settings-from-mclibs]]
- `/mcpackage log`, and every change in the event and audit log of MCLibs: complete, see [[2026-12-28-event-and-audit-log]]

## Build and Test Health

| Check | Command | Last Result | Verified |
|-------|---------|-------------|----------|
| Build and tests | `./gradlew build` | passed | 2026-12-28 |

## Versions and Environment

- Project version 0.26.0: `project-version` in `gradle.properties`.
- Convention plugin `io.github.mcengine.build-logic` 0.6.0: `build.gradle`.
- Shared code from MCLibs 0.15.0 (`compileOnly`, `depend`): see [[module-boundaries]].
- Java 25 toolchain through the convention plugin ([[gradle-build-rules]]).

## Last Change

- [[2027-01-02-built-in-plugins|Built-In Plugins]]
