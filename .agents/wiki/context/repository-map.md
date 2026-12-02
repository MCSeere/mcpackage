---
name: Repository Map
description: Layout, modules, packages, build commands and version carrier of the MCPackage repository.
---

# Repository Map

MCPackage (`MCSeere/mcpackage`) is a plugin package manager for SpigotMC, PaperMC and
FoliaMC. It searches, version-checks, resolves dependencies for and downloads plugin jars
from GitHub, GitLab, Modrinth, Hangar and SpigotMC, and offers each operation to MCAgents
as an AI tool.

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

Module rules: [Module Boundaries](../../architecture/module-boundaries.md).

## Key files

* `settings.gradle` lists the modules and the MCEngine plugin repository.
* The root `build.gradle` applies only `io.github.mcengine.build-logic`, which supplies
  group, version, Maven Central, the Java 25 toolchain, publishing and Shadow.
* `platforms/engine/src/main/resources/plugin.yml` and `config.yml` are the descriptors
  shipped in the universal jar. The shadow jar drops the copies from the platform jars.
* `wiki/` holds the human pages, routed by
  [Project Wiki Index](../../index/project-wiki-index.md).
* `.github/workflows/publish.yml` and `release.yml` publish the libraries and the jar.

## Commands

* `./gradlew build` compiles, runs every JUnit 5 test and builds the shadow jar. The
  engine's `exportJar` runs after it and copies the jar to the root `build/` folder.
* Set `ENGINE_PLUGIN_JAR_PATH` to a server's `plugins` folder to have `exportJar` also
  replace the MCPackage jar there.
* Resolving the convention plugin needs `GITHUB_ACTOR` and `GITHUB_TOKEN`.

## Version

`project-version` in `gradle.properties` is the single version for every module.
Release notes live under `wiki/logs/{Major}/{Minor}/{Patch}/`.

## Local scratch

`.agents/plans/` is ignored by git. Working plans stay there and are never committed.
