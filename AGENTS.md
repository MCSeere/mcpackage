---
name: Agent Entry File
description: Entry point for AI agents working in mcpackage. Summarizes the repository and links to detailed docs, skills, current state, and history.
tags:
  - agents/entry
updated: 2026-12-24
---

# Agent Entry File

> [!info] Audience
> This file and everything under `.agents/` are written for AI agents working in this repository. Human-facing documentation lives in `README.md` and `wiki/`.

`mcpackage` builds MCPackage, a plugin package manager for SpigotMC, PaperMC and FoliaMC shipped as one universal jar. It searches, version-checks, resolves dependencies for and downloads plugin jars from GitHub, GitLab, Modrinth, Hangar and SpigotMC, and exposes each operation to MCAgents as an AI tool.

## Tech Stack

- Java 25 toolchain, Gradle multi-project with the committed wrapper (`gradlew`, `settings.gradle`)
- Shared build logic from `io.github.mcengine.build-logic` (`build.gradle`); Shadow builds the universal jar
- JUnit 5 tests in `common`, `tools` and `bukkit`
- Version 0.26.0 in `project-version` of `gradle.properties`, group `io.github.mcseere`

## Repository Map

| Path | Purpose |
|------|---------|
| `api/` | Models, `IPlatformProvider`, `Permissions`, `ProviderException`. Published. |
| `common/` | `MCPackageProvider` (the one API file), platform providers, descriptors, services, version files. Published. |
| `tools/` | AI tools, one class per operation. Bundled, not published. |
| `bukkit/` | All server code: `MCPackageLifecycle`, commands, config, reports, update swap. Published. Holds `plugin.yml` and `DefaultSettings`, and builds the server jar. |
| `.github/workflows/` | `publish.yml` and `release.yml`. |
| `skills/` | Skills for developers of other plugins, published on the website. |
| `wiki/` | Human documentation and release logs. |

## Key Boundaries

- `MCPackageProvider` in `common` is the whole API: each function guards at most once and delegates. Commands and AI tools call it. It checks no permission. See [Decision 0007](.agents/decisions/0007-one-api-file.md).
- `MCPackagePlugin` holds only what the server calls and hands it to `MCPackageLifecycle`. Put API in `MCPackageProvider`, never in the plugin class.
- `api`, `common` and `tools` stay pure Java; shared code comes from MCLibs, never shaded. See [Module Boundaries](.agents/architecture/module-boundaries.md).
- What a server runs is in its own files, the newest versions in the shared database: [Decision 0011](.agents/decisions/0011-version-files-and-newest-versions.md).
- Every command and tool has its own permission node. See [Permission Nodes](.agents/permissions/permission-nodes.md).
- Never change `project-version` without the owner's approval. See [Gradle Build Rules](.agents/build/gradle-build-rules.md).
- Every change is written to the log of MCLibs by `PackageLog`. Wrap a new operation that changes something in it.

## External Integrations

- MCLibs, hard dependency (0.15.0 or newer): the agent contract, the scheduler, the server type, HTTP, JSON and the GitHub and GitLab clients. MCAgents, soft dependency, runs the tools through that contract. See [Module Boundaries](.agents/architecture/module-boundaries.md).
- Plugin sources GitHub, GitLab, Modrinth, Hangar and SpigotMC over HTTP: [Package Platforms](.agents/providers/package-platforms.md).

## Documentation

- [Repository Map](.agents/architecture/repository-map.md): modules, packages, key files
- [Module Boundaries](.agents/architecture/module-boundaries.md): what each module may reference
- [Permission Nodes](.agents/permissions/permission-nodes.md): command and tool gating
- [Package Platforms](.agents/providers/package-platforms.md): providers and platform settings
- [Gradle Build Rules](.agents/build/gradle-build-rules.md): modules, publishing, jar export
- [Release Workflows](.agents/ci/release-workflows.md): Publish and Release

## Skills

For changing this repository:

- [Add a Provider Function](.agents/skills/add-provider-function/SKILL.md): new function of `MCPackageProvider`
- [Build and Test MCPackage](.agents/skills/build-and-test/SKILL.md): build, test, jar
- [Add a Subcommand](.agents/skills/add-subcommand/SKILL.md): new `/mcpackage` subcommand
- [Add a Config Key](.agents/skills/add-config-key/SKILL.md): new `DefaultSettings` setting
- [Add a Package Platform](.agents/skills/add-package-platform/SKILL.md): new plugin source
- [Add a Tool Operation](.agents/skills/add-tool-operation/SKILL.md): new AI tool kind
- [Publish a Release](.agents/skills/publish-release/SKILL.md): release branch and publishing
- [Maintain Agent Docs](.agents/skills/maintain-agent-docs/SKILL.md): keep these docs current

For using MCPackage from another plugin (published, public contract only):

- [mcpackage-search-plugins](skills/mcpackage-search-plugins/SKILL.md): find plugins and their project ids
- [mcpackage-read-versions](skills/mcpackage-read-versions/SKILL.md): versions, files and dependencies
- [mcpackage-install-plugin](skills/mcpackage-install-plugin/SKILL.md): install one project
- [mcpackage-record-plugin](skills/mcpackage-record-plugin/SKILL.md): record a jar already in the folder
- [mcpackage-uninstall-plugin](skills/mcpackage-uninstall-plugin/SKILL.md): remove a recorded plugin
- [mcpackage-update-plugins](skills/mcpackage-update-plugins/SKILL.md): check or stage updates
- [mcpackage-save-versions](skills/mcpackage-save-versions/SKILL.md): tell MCPackage which versions run
- [mcpackage-read-installed](skills/mcpackage-read-installed/SKILL.md): read the install records

## State and History

- [Project Status](.agents/state/project-status.md): current state of the repository
- [Open Work](.agents/state/open-work.md): in-progress and planned work
- [Known Issues](.agents/state/known-issues.md): known bugs and limitations
- [History Index](.agents/history/history-index.md): chronological record of changes
- [Decisions Index](.agents/decisions/decisions-index.md): significant technical decisions

## Working Rules

- Before starting a task, read Project Status and Open Work.
- After changing the repository, update the affected `.agents/` files and add a history entry, as described in [Maintain Agent Docs](.agents/skills/maintain-agent-docs/SKILL.md).
