---
name: Gradle Build Rules
description: How the MCPackage Gradle build is wired, which modules publish, how the universal jar is produced and which credentials a build needs.
tags:
  - agents/domain
  - area/build
related:
  - "[[module-boundaries]]"
  - "[[release-workflows]]"
source-paths:
  - build.gradle
  - settings.gradle
  - gradle.properties
  - common/build.gradle
  - tools/build.gradle
  - bukkit/build.gradle
updated: 2026-12-22
---

# Gradle Build Rules

The root build applies the MCEngine convention plugin and the engine module produces the one distributed jar.

## Structure

| Path | Role |
|------|------|
| `build.gradle` | Applies `io.github.mcengine.build-logic` 0.3.0 and sets `pluginName` and, for the MCLibs libraries, `packageRepositories` in `mcengineBuild`. The plugin supplies group and version, Maven Central and the server repositories, the Java 25 toolchain, UTF-8, the server API and test dependencies, `plugin.yml` expansion, GitHub Packages publishing and the shaded engine jar. |
| `settings.gradle` | Includes `:api`, `:common`, `:tools`, `:bukkit` and `:platforms:engine`. The convention plugin comes from the Gradle Plugin Portal. |
| `common`, `tools`, `bukkit` `build.gradle` | Only the dependencies that module adds. `api` and `platforms/engine` need no build file. |
| `gradle.properties` | Identity keys `project-group`, `git-org-name`, `git-repository` and the single `project-version`. |

## Rules and Invariants

- `project-version` is the only version carrier; change it only with the owner's approval ([Publish a Release](../skills/publish-release/SKILL.md)).
- Only `platforms:engine` bundles the other modules ([[module-boundaries]]).
- `api`, `common` and `bukkit` publish as `mcpackage-api`, `mcpackage-common` and `mcpackage-bukkit`. `tools` and `platforms:engine` never publish.
- The MCLibs libraries resolve from the GitHub Packages of `MCEngine/plugin-libs`, so a build needs `GITHUB_ACTOR` and `GITHUB_TOKEN`.
- The universal jar is `platforms/engine/build/libs/MCPackage-{version}.jar`.
- Configuration cache, parallel execution and the build cache are on in `gradle.properties`.
