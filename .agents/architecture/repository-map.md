---
name: Repository Map
description: Layout, modules, packages, build commands and version carrier of the MCPackage repository.
tags:
  - agents/domain
  - area/architecture
related:
  - "[[module-boundaries]]"
  - "[Build and Test MCPackage](../skills/build-and-test/SKILL.md)"
source-paths:
  - settings.gradle
  - platforms/
  - gradle.properties
updated: 2026-12-24
---

# Repository Map

Modules, packages and key files of the MCPackage plugin package manager. Human pages live in `wiki/`: `commands.md`, `configuration.md`, `ai-tools.md`, `platforms.md`, `installation.md` and `logs/`.

## Modules

All Java code lives under `io.github.mcseere.mcpackage.{module}`.

| Module | Holds | Published |
|---|---|---|
| `api` | Models, `IPlatformProvider`, `Permissions`, `ProviderException`. | Yes, `mcpackage-api` |
| `common` | `MCPackageProvider` in the root package (the one API file), platform providers, descriptors, package services, AI file choice, state stores (file and central). | Yes, `mcpackage-common` |
| `tools` | The AI tools, one class per operation built once per platform by `PackageTools`. | No, bundled only |
| `bukkit` | `MCPackageLifecycle`, commands, config, reports, the tools' server side, update swap. | Yes, `mcpackage-bukkit` |
| `platforms:engine` | `plugin.yml` and `config.yml`. Its shadow jar is the one universal jar. | No |

Module rules: [[module-boundaries|Module Boundaries]].

## Key files

* `settings.gradle` lists the modules.
* The root `build.gradle` applies `io.github.mcengine.build-logic`, which supplies what
  every module shares.
* `platforms/engine/src/main/resources/plugin.yml` and `config.yml` are the descriptors
  shipped in the universal jar.
* `.github/workflows/publish.yml` and `release.yml` publish the libraries and the jar.

Build and test commands are in [Build and Test MCPackage](../skills/build-and-test/SKILL.md); build wiring is in [[gradle-build-rules]].

## Version

`project-version` in `gradle.properties` is the single version for every module.
Release notes live under `wiki/logs/{Major}/{Minor}/{Patch}/`.
