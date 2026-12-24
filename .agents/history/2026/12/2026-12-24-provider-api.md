---
name: 2026-12-24 Provider API
description: Task record for putting MCPackage's API into MCPackageProvider.
tags:
  - agents/history
  - area/architecture
date: 2026-12-24
---

# Provider API

**Status:** done on branch `refactor/provider-api`, not released; planned for 0.14.0

## Goal

One class holds the whole API of MCPackage, for its own commands and tools and for other plugins.

## Changes

- Added `common/MCPackageProvider`, registered with the services manager.
- Added `PackageServices`, `PlatformQueries` and `RecordService` in `common/service`. The record check moved from `BukkitPackageToolPort` to `RecordService`.
- Commands and AI tools call the provider. `PackageToolPort` keeps only the permission and installed-plugin checks.

## Breaking

- `MCPackagePlugin.runtime()` is gone, `reloadRuntime()` is private and `MCPackageRuntime` holds only the settings and the services.
- `PackageToolPort` lost `provider`, `installed`, `install` and `recordPackage`; `PackageTools.all` takes the provider.
- `InstallService.pluginsDirectory()` is gone. The `Handle*` constructors changed.

## Verification

- The full build passes. Not run on a live server.

## Skills (branch `docs/agent-skill`)

- Added seven skills in `skills/` for developers of other plugins; every Java example compiled against the built modules.
- Added `add-provider-function`; the other repository skills now stand alone.
