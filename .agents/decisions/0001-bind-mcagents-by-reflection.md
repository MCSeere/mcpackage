---
name: 0001 Bind MCAgents by Reflection
description: The tools module binds to MCAgents by reflection only and the Bukkit side registers the tools only when MCAgents is present.
tags:
  - agents/decision
  - area/architecture
date: 2026-10-27
status: accepted
related:
  - "[[module-boundaries]]"
---

# 0001 Bind MCAgents by Reflection

## Context

`api`, `common` and `tools` are pure Java, and MCAgents is an optional plugin.

## Decision

`tools` is written against a local mirror of the MCAgents `AITool` contract and is exposed through `MCAgentsToolAdapter` and a reflective proxy. `bukkit/bridge/mcagents` registers the tools only when MCAgents is present (`softdepend`). The server side supplies what a tool needs through `PackageToolPort`.

## Consequences

- No MCAgents type appears in `api`, `common` or `tools`.
- MCPackage runs without MCAgents.

## Evidence

- [[module-boundaries]]
- `tools/src/main/java/io/github/mcseere/mcpackage/tools/MCAgentsToolAdapter.java`
