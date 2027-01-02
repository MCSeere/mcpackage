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
updated: 2027-01-02
---

# Permission Nodes

* Every node starts with `mcseere.mcpackage.` and is named once in
  `io.github.mcseere.mcpackage.api.Permissions`. `mcseere.mcpackage.*` grants them all.
* Subcommands check their node first through `bukkit.Permissions.check`. Tools check it
  through `ToolAccess` in `PlatformTool`.
* Every `/mcpackage` subcommand (alias `/package`) needs its own node. Each subcommand node
  grants `mcseere.mcpackage.command` as a child, so a sender holding none never sees the
  command.
* Every node defaults to `op`, because the plugin changes what the server runs.
* The command and the AI tools check the same nodes. Discovery, version and dependency
  tools need `mcseere.mcpackage.search`; download tools need `mcseere.mcpackage.install`; the
  list, uninstall and update tools need the node of their subcommand.
* Every tool names its node, because `AgentTool.getPermission()` has no default. MCAgents
  filters a player's tools by it.
* A tool that installs, records, uninstalls or updates returns `true` from `AgentTool.needsConfirmation()`, so
  MCAgents asks the person first. Text the AI reads must never change `plugins/` alone.
* Adding a node is a step of [Add a Subcommand](../skills/add-subcommand/SKILL.md) and
  [Add a Tool Operation](../skills/add-tool-operation/SKILL.md).
