---
name: 2026-12-22 Optimize Plugin
description: Task record for building MCPackage with build-logic 0.3.0 from one platform module, sharing code through MCLibs and giving each class one job; closes with release 0.12.0.
tags:
  - agents/history
  - area/build
date: 2026-12-22
---

# Optimize Plugin

**Status:** in progress

## Goal

Less code to maintain with the same behaviour: the build comes from the convention plugin, one platform module is left, code other MCEngine family plugins also carry comes from the MCLibs plugin, and each class has one job.

## Tasks

| # | Title | Branch | Scope |
|---|---|---|---|
| 1 | Build with the convention plugin only | `build/convention-plugin` | Gradle files, `platforms/` |
| 2 | Share code through MCLibs and split mixed classes | `refactor/single-responsibility` | `common`, `tools`, `bukkit`, `platforms/engine` |
| 3 | Keep commands off the game thread and recognize Paper | `fix/command-threading` | `common/service`, `bukkit` |
| 4 | Release 0.12.0 | `release/0.12.0` | version, changelog, human and agent docs |

## Progress
