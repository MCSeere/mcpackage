---
name: Agent Entry File
description: Entry point for AI agents working in mcpackage. Summarizes the repository and links to detailed docs, skills, current state, and history.
tags:
  - agents/entry
updated: 2026-12-05
---

# Agent Entry File

> [!info] Audience
> This file and everything under `.agents/` are written for AI agents working in this repository. Human-facing documentation lives in `README.md` and `wiki/`.

`mcpackage` builds MCPackage, a plugin package manager for SpigotMC, PaperMC and FoliaMC shipped as one universal jar. It searches, version-checks, resolves dependencies for and downloads plugin jars from GitHub, GitLab, Modrinth, Hangar and SpigotMC, and exposes each operation to MCAgents as an AI tool. It ships disabled (`enable: false` in `config.yml`).

## Tech Stack

- Java 25 toolchain, Gradle multi-project with the committed wrapper (`gradlew`, `settings.gradle`)
- Shared build logic from `io.github.mcengine.build-logic` (`build.gradle`); Shadow builds the universal jar
- JUnit 5 tests in `common`, `tools` and `bukkit`
- Version 0.11.2 in `project-version` of `gradle.properties`, group `io.github.mcseere`

## Repository Map

| Path | Purpose |
|------|---------|
| `api/` | Models, `IPlatformProvider`, `Permissions`, `ProviderException`. Published. |
| `common/` | Platform providers, HTTP, JSON, descriptors, services, state stores. Published. |
| `tools/` | AI tools per platform and the reflective MCAgents adapter. Bundled, not published. |
| `bukkit/` | Shared server core: commands, config, MCAgents bridge, reports, update swap. Published. |
| `platforms/spigotmc/`, `platforms/papermc/`, `platforms/foliamc/` | Per-platform bootstrap. |
| `platforms/engine/` | Universal entry point and the shipped jar. |
| `.github/workflows/` | `publish.yml` and `release.yml`. |
| `wiki/` | Human documentation and release logs. |

## Key Boundaries

- `api`, `common` and `tools` stay pure Java; MCAgents is bound by reflection only. See [Module Boundaries](.agents/architecture/module-boundaries.md).
- Every command and tool has its own permission node. See [Permission Nodes](.agents/permissions/permission-nodes.md).
- Never change `project-version` without the owner's approval. See [Gradle Build Rules](.agents/build/gradle-build-rules.md).

## External Integrations

- MCAgents, soft dependency: tools are registered through `bukkit/bridge/mcagents`; contract in [Module Boundaries](.agents/architecture/module-boundaries.md).
- Plugin sources GitHub, GitLab, Modrinth, Hangar and SpigotMC over HTTP: [Package Platforms](.agents/providers/package-platforms.md).

## Documentation

- [Repository Map](.agents/architecture/repository-map.md): modules, packages, key files
- [Module Boundaries](.agents/architecture/module-boundaries.md): what each module may reference
- [Permission Nodes](.agents/permissions/permission-nodes.md): command and tool gating
- [Package Platforms](.agents/providers/package-platforms.md): providers and platform settings
- [Gradle Build Rules](.agents/build/gradle-build-rules.md): modules, publishing, jar export
- [Release Workflows](.agents/ci/release-workflows.md): Publish and Release

## Skills

- [Build and Test MCPackage](.agents/skills/build/build-and-test.md): build, test, jar
- [Add a Subcommand](.agents/skills/commands/add-subcommand.md): new `/mcpackage` subcommand
- [Add a Config Key](.agents/skills/config/add-config-key.md): new `config.yml` setting
- [Add a Package Platform](.agents/skills/providers/add-package-platform.md): new plugin source
- [Add a Tool Operation](.agents/skills/tools/add-tool-operation.md): new AI tool kind
- [Publish a Release](.agents/skills/release/publish-release.md): release branch and publishing
- [Maintain Agent Docs](.agents/skills/agent-docs/maintain-agent-docs.md): keep these docs current

## State and History

- [Project Status](.agents/state/project-status.md): current state of the repository
- [Open Work](.agents/state/open-work.md): in-progress and planned work
- [Known Issues](.agents/state/known-issues.md): known bugs and limitations
- [History Index](.agents/history/history-index.md): chronological record of changes
- [Decisions Index](.agents/decisions/decisions-index.md): significant technical decisions

## Working Rules

- Before starting a task, read Project Status and Open Work.
- After changing the repository, update the affected `.agents/` files and add a history entry, as described in [Maintain Agent Docs](.agents/skills/agent-docs/maintain-agent-docs.md).
