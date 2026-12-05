---
name: 0004 Adopt the Shared Gradle Convention Plugin
description: The root build applies io.github.mcengine.build-logic instead of copied build logic.
tags:
  - agents/decision
  - area/build
date: 2026-11-08
status: accepted
related:
  - "[[gradle-build-rules]]"
  - "[[2026-11-08-gradle-plugin-adoption]]"
---

# 0004 Adopt the Shared Gradle Convention Plugin

## Context

The root `build.gradle` carried build logic copied from sibling plugins.

## Decision

The root `build.gradle` applies only `io.github.mcengine.build-logic`, which supplies group, version, the Java 25 toolchain, publishing and Shadow.

## Consequences

- Builds need `GITHUB_ACTOR` and `GITHUB_TOKEN` to resolve the plugin.
- Published coordinates did not change.

## Evidence

- `build.gradle`, `settings.gradle`
- [[2026-11-08-gradle-plugin-adoption]]
