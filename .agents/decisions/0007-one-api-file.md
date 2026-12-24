---
name: 0007 One API File
description: MCPackage offers its whole API through MCPackageProvider, registered with Bukkit's services manager.
tags:
  - agents/decision
  - area/architecture
date: 2026-12-24
status: accepted
related:
  - "[[module-boundaries]]"
---

# 0007 One API File

## Context

Other plugins had no supported way into MCPackage. Commands and AI tools each reached the services, the platform providers and the record store on their own.

## Decision

`common/MCPackageProvider` holds every API function and no logic. Commands and tools call it, and `MCPackagePlugin` registers it under its own class with `ServicePriority.Normal`. There is no static instance. It takes a supplier of `PackageServices`, so one registration survives `/package reload`. It checks no permission: commands and tools check before they call it.

## Consequences

- A new API function is added to the provider, with its work in a class of `common/service`.
- Any plugin on the server can install, uninstall and update through it, as any plugin can already write to the plugins folder. A caller that acts for a player checks that player.
- `MCPackagePlugin.runtime()` and `InstallService.pluginsDirectory()` are gone, and `PackageToolPort` shrank, which breaks code that used them.

## Evidence

- `common/src/main/java/io/github/mcseere/mcpackage/common/MCPackageProvider.java`, `MCPackagePlugin.onEnable`
