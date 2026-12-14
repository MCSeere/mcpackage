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
  - platforms/engine/build.gradle
updated: 2026-12-05
---

# Gradle Build Rules

The root build applies the MCEngine convention plugin and the engine module produces the one distributed jar.

## Structure

| Path | Role |
|------|------|
| `build.gradle` | Applies `io.github.mcengine.build-logic` 0.1.0 and sets `developerUrl` in `mcengineBuild`. The plugin supplies group, version, the Java 25 toolchain, publishing and Shadow. |
| `settings.gradle` | Includes `:api`, `:common`, `:tools`, `:bukkit` and `:platforms:{spigotmc,papermc,foliamc,engine}`. Resolves the plugin from `https://maven.pkg.github.com/MCEngine/gradle-plugin`. |
| `gradle.properties` | Identity keys `project-group`, `git-org-name`, `git-repository` and the single `project-version`. |
| `platforms/engine/build.gradle` | Builds the universal shadow jar and registers `exportJar`; `build.finalizedBy exportJar`. |

## Rules and Invariants

- `project-version` is the only version carrier; change it only with the owner's approval ([Publish a Release](../skills/publish-release/SKILL.md)).
- `bukkit` and the platform modules take their sibling modules `compileOnly`; only `platforms:engine` bundles them with `implementation` ([[module-boundaries]]).
- `api`, `common` and `bukkit` publish as `mcpackage-api`, `mcpackage-common` and `mcpackage-bukkit`. `tools` and the platform modules never publish.
- Resolving the convention plugin needs `GITHUB_ACTOR` and `GITHUB_TOKEN` in the environment. Never write their values into a file.
- `exportJar` copies the jar to the root `build/` folder and, when `ENGINE_PLUGIN_JAR_PATH` names an existing directory, into that directory, deleting older jars there whose names start with the project name.
- Configuration cache, parallel execution and the build cache are on in `gradle.properties`.
