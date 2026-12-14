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
updated: 2026-12-05
---

# Repository Map

Modules, packages and key files of the MCPackage plugin package manager. Human pages live in `wiki/`: `commands.md`, `configuration.md`, `ai-tools.md`, `platforms.md`, `installation.md` and `logs/`.

## Modules

All Java code lives under `io.github.mcseere.mcpackage.{module}`.

| Module | Holds | Published |
|---|---|---|
| `api` | Models, `IPlatformProvider`, `Permissions`, `ProviderException`. | Yes, `mcpackage-api` |
| `common` | Platform providers, HTTP, JSON, descriptors, package services, AI file choice, state stores (file and central), version comparison. | Yes, `mcpackage-common` |
| `tools` | The AI tools, one package per platform, and the reflective MCAgents adapter. | No, bundled only |
| `bukkit` | Shared Bukkit core: commands, config, MCAgents bridge, platform support, reports, update swap. | Yes, `mcpackage-bukkit` |
| `platforms:spigotmc`, `platforms:papermc`, `platforms:foliamc` | Per-platform bootstrap and `PlatformSupport`. | No |
| `platforms:engine` | `MCPackageEnginePlugin`, which detects the server and installs the matching `PlatformSupport`. Its shadow jar is the one universal jar. | No |

Module rules: [[module-boundaries|Module Boundaries]].

## Key files

* `settings.gradle` lists the modules and the MCEngine plugin repository.
* The root `build.gradle` applies only `io.github.mcengine.build-logic`, which supplies
  group, version, Maven Central, the Java 25 toolchain, publishing and Shadow.
* `platforms/engine/src/main/resources/plugin.yml` and `config.yml` are the descriptors
  shipped in the universal jar. The shadow jar drops the copies from the platform jars.
* `.github/workflows/publish.yml` and `release.yml` publish the libraries and the jar.

Build and test commands are in [Build and Test MCPackage](../skills/build-and-test/SKILL.md); build wiring is in [[gradle-build-rules]].

## Version

`project-version` in `gradle.properties` is the single version for every module.
Release notes live under `wiki/logs/{Major}/{Minor}/{Patch}/`.
