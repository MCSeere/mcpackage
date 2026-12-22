---
name: Project Status
description: Current state of the mcpackage repository, including implemented capabilities, build and test health, and versions, as last verified.
tags:
  - agents/state
updated: 2026-12-22
---

# Project Status

> [!abstract] Snapshot
> `mcpackage` is at version 0.11.2. It is a plugin package manager for SpigotMC, PaperMC and FoliaMC, shipped as one universal jar, that searches, version-checks, resolves dependencies for and downloads plugin jars from GitHub, GitLab, Modrinth, Hangar and SpigotMC, and offers each operation to MCAgents as an AI tool. It ships disabled (`enable: false`).

## Implemented Capabilities

- Five package platforms with providers and tool packages: complete, see [[package-platforms]]
- `/mcpackage` command (alias `/package`) with one permission node per subcommand: complete, see [[permission-nodes]]
- AI tools offered through the MCLibs agent contract, each with a permission node: complete, see [[module-boundaries]]
- Installed package records in files or on the central server: complete, see [[package-platforms]]
- AI file choice, `/package uninstall` and the update folder swap: complete, see the history entries listed in [[history-index]]
- Publish and Release workflows: complete, see [[release-workflows]]

## Build and Test Health

| Check | Command | Last Result | Verified |
|-------|---------|-------------|----------|
| Build and tests | `./gradlew build` | not run | 2026-12-05 |

## Versions and Environment

- Project version 0.11.2: `project-version` in `gradle.properties`.
- Convention plugin `io.github.mcengine.build-logic` 0.1.0: `build.gradle`.
- Java 25 toolchain through the convention plugin ([[gradle-build-rules]]).

## Last Change

- [[2026-12-05-update-agent-docs|Update Agent Docs]]
