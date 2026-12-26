---
name: Project Status
description: Current state of the mcpackage repository, including implemented capabilities, build and test health, and versions, as last verified.
tags:
  - agents/state
updated: 2026-12-26
---

# Project Status

> [!abstract] Snapshot
> `mcpackage` is at version 0.20.0. It is a plugin package manager for SpigotMC, PaperMC and FoliaMC, shipped as one universal jar, that searches, version-checks, resolves dependencies for and downloads plugin jars from GitHub, GitLab, Modrinth, Hangar and SpigotMC, and offers each operation to MCAgents as an AI tool.

## Implemented Capabilities

- Seven skills for developers of other plugins in `skills/`: complete
- `MCPackageProvider`, the API for other plugins, on the services manager: complete, see [[module-boundaries]]
- Five package platforms with one provider each: complete, see [[package-platforms]]
- `/mcpackage` command (alias `/package`) with one permission node per subcommand: complete, see [[permission-nodes]]
- AI tools offered through the MCLibs agent contract, each with a permission node: complete, see [[module-boundaries]]
- Installed package records in files or on the central server: complete, see [[package-platforms]]
- AI file choice, `/package uninstall` and the update folder swap: complete, see the history entries listed in [[history-index]]
- Publish and Release workflows: complete, see [[release-workflows]]
- `/mcpackage version check` and one check after every server start, through `PluginVersions` of MCLibs.
- `/mcpackage ask` and `/mcpackage chat`, and settings in the database of MCLibs: complete, see [[0010-settings-from-mclibs]]

## Build and Test Health

| Check | Command | Last Result | Verified |
|-------|---------|-------------|----------|
| Build and tests | `./gradlew build` | passed | 2026-12-26 |

## Versions and Environment

- Project version 0.20.0: `project-version` in `gradle.properties`.
- Convention plugin `io.github.mcengine.build-logic` 0.5.1: `build.gradle`.
- Shared code from MCLibs 0.9.0 (`compileOnly`, `depend`): see [[module-boundaries]].
- Java 25 toolchain through the convention plugin ([[gradle-build-rules]]).

## Last Change

- [[2026-12-26-settings-and-ask|Settings in the Database, Ask and Chat]]
