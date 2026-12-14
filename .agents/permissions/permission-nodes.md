---
name: Permission Nodes
description: How every MCPackage command and AI tool is gated by a permission node.
tags:
  - agents/domain
  - area/permissions
related:
  - "[Add a Subcommand](../skills/add-subcommand/SKILL.md)"
  - "[Add a Tool Operation](../skills/add-tool-operation/SKILL.md)"
source-paths:
  - api/src/main/java/io/github/mcseere/mcpackage/api/Permissions.java
  - bukkit/src/main/java/io/github/mcseere/mcpackage/bukkit/Permissions.java
updated: 2026-12-05
---

# Permission Nodes

* Every node starts with `mcseere.mcpackage.` and is named once in
  `io.github.mcseere.mcpackage.api.Permissions`. `mcseere.mcpackage.*` grants them all.
* Subcommands check their node first through `bukkit.Permissions.check`. Tools check it
  through `ToolAccess` in `AbstractPlatformTool`.
* Every `/mcpackage` subcommand (alias `/package`) needs its own node. Each subcommand node
  grants `mcseere.mcpackage.command` as a child, so a sender holding none never sees the
  command.
* Every node defaults to `op`, because the plugin changes what the server runs.
* The command and the AI tools check the same nodes. Discovery, version and dependency
  tools need `mcseere.mcpackage.search`; download tools need `mcseere.mcpackage.install`.
* A tool that names no node gets `mcseere.mcpackage.tool.{tool name}` from
  `PluginTool.getPermission()`. MCAgents 6.9.0 and later filter a player's tools by it.
* Adding a node is a step of [Add a Subcommand](../skills/add-subcommand/SKILL.md) and
  [Add a Tool Operation](../skills/add-tool-operation/SKILL.md).
