---
name: Build and Test MCPackage
description: Build every module, run the JUnit tests and build the universal jar with the committed Gradle wrapper. Use before reporting any code change complete.
tags:
  - agents/skill
  - area/build
related:
  - "[[gradle-build-rules]]"
  - "[[repository-map]]"
updated: 2026-12-05
---

# Build and Test MCPackage

Compiles all eight modules, runs every JUnit 5 test and builds the universal shadow jar.

## When to Use

- After any change under `api/`, `common/`, `tools/`, `bukkit/` or `platforms/`.
- Before opening a pull request that changes code.

## Prerequisites

- The committed wrapper `./gradlew`; never a system `gradle`.
- `GITHUB_ACTOR` and `GITHUB_TOKEN` exported, because `settings.gradle` resolves the `io.github.mcengine.build-logic` plugin from GitHub Packages ([[gradle-build-rules]]).

## Steps

1. Build and test everything. The engine `shadowJar` is part of `build` and `exportJar` runs after it.
   ```bash
   ./gradlew build
   ```
2. Optional: set `ENGINE_PLUGIN_JAR_PATH` to a server's `plugins` folder so `exportJar` also replaces the MCPackage jar there.
3. To run the tests of one module:
   ```bash
   ./gradlew :common:test
   ```

## Verification

- `./gradlew build` ends with `BUILD SUCCESSFUL`.
- The root `build/` folder holds the exported universal jar.

## Troubleshooting

> [!failure] Plugin resolution returns 401 or 403
> `GITHUB_ACTOR` or `GITHUB_TOKEN` is missing, or the token lacks `read:packages`. Export both and rerun.

## Related

- [[gradle-build-rules|Gradle Build Rules]]
