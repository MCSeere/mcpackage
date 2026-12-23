---
name: 0006 Shared Code from MCLibs
description: MCPackage uses the MCLibs server plugin for the agent contract, scheduling and the central client, and keeps no copies.
tags:
  - agents/decision
  - area/architecture
date: 2026-12-22
status: accepted
related:
  - "[[module-boundaries]]"
  - "[[0001-bind-mcagents-by-reflection]]"
---

# 0006 Shared Code from MCLibs

## Context

MCPackage carried its own copies of code every MCEngine family plugin needs: a mirror of the MCAgents tool interface with a reflective adapter, the `agents` settings, a scheduler per server and a central server client.

## Decision

Depend on the MCLibs plugin at runtime (`depend` in `plugin.yml`) and compile against its published `plugin-libs-*` libraries as `compileOnly`. MCAgents implements the MCLibs `AgentService` and registers it with Bukkit's services manager; MCPackage looks it up there on each use. MCAgents stays optional. This supersedes [[0001-bind-mcagents-by-reflection]].

## Consequences

- A change to the agent contract fails the build instead of failing at runtime.
- MCPackage needs MCLibs 0.2.0 or newer on the server, and the AI tools need MCAgents 7.0.0 or newer.
- The libraries resolve from GitHub Packages, so a build needs `GITHUB_ACTOR` and `GITHUB_TOKEN`.
- `UpdateFolderSwap` must not use MCLibs: it runs at JVM exit, after every plugin is unloaded.

## Evidence

- `build.gradle`, `platforms/engine/src/main/resources/plugin.yml`, [[2026-12-22-optimize-plugin]]
