---
name: 0002 Gate Every Command and Tool by a Permission Node
description: Every subcommand and AI tool has its own permission node, defaulting to op, shared by the command and the tools.
tags:
  - agents/decision
  - area/permissions
date: 2026-11-12
status: accepted
related:
  - "[[permission-nodes]]"
  - "[[2026-11-12-tool-permissions]]"
---

# 0002 Gate Every Command and Tool by a Permission Node

## Context

The plugin changes what the server runs, and MCAgents 6.9.0 and later filter a player's tools by permission node.

## Decision

Every node starts with `mcseere.mcpackage.`, is named once in `api/Permissions` and defaults to `op`. Each `/mcpackage` subcommand needs its own node, and each tool checks the same nodes through `ToolAccess`. A tool without a node gets `mcseere.mcpackage.tool.{tool name}` from `PluginTool.getPermission()`.

## Consequences

- A new subcommand or tool declares its node in all four `plugin.yml` files; `PermissionDeclarationsTest` fails otherwise.

## Evidence

- [[permission-nodes]]
- [[2026-11-12-tool-permissions]]
