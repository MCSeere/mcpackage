---
name: build-and-test
description: Build every module, run the JUnit tests and build the universal jar with the committed Gradle wrapper. Use before reporting any code change complete.
metadata:
  tags: agents/skill area/build
  related: "gradle-build-rules repository-map"
  updated: "2026-12-22"
---

# Build and Test MCPackage

Compiles all five modules, runs every JUnit 5 test and builds the universal shadow jar.

## When to Use

- After any change under `api/`, `common/`, `tools/`, `bukkit/` or `platforms/`.
- Before opening a pull request that changes code.

## Prerequisites

- The committed wrapper `./gradlew`; never a system `gradle`.
- `GITHUB_ACTOR` and `GITHUB_TOKEN` set: the MCLibs libraries come from the GitHub Packages of `MCEngine/plugin-libs`.

## Steps

1. Build and test everything. `build` includes the universal jar.
   ```bash
   ./gradlew build
   ```
2. To run the tests of one module:
   ```bash
   ./gradlew :common:test
   ```

## Verification

- `./gradlew build` ends with `BUILD SUCCESSFUL`.
- `platforms/engine/build/libs/MCPackage-{version}.jar` exists.

## Related

- [[gradle-build-rules|Gradle Build Rules]]
