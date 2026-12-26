---
name: 0012 Tokens and Files in MCLibs
description: MCPackage has no folder; tokens come from the shared table of MCLibs and waiting jars are in the folder of MCLibs.
tags:
  - agents/decision
date: 2026-12-26
status: accepted
related:
  - "[[0011-version-files-and-newest-versions]]"
---

# 0012 Tokens and Files in MCLibs

## Context

The owner wants files only in the folder of MCLibs, and one table of platform tokens for all plugins.

## Decision

- Tokens come from `PlatformTokens` of MCLibs, by platform and project. `platforms.*.token` is gone.
- `TokenProvider` stands before each platform, so the providers still know nothing of the lookup. A search sends the `global` token, because it is about no project.
- The version texts are in `local.db` through `LocalData.files`.
- `downloads/`, `update/` and `uninstall/` are in `plugins/MCLibs/mcpackage/`. They must be on the file system of `plugins/`, because `UpdateFolderSwap` moves jars, and they must work in `onLoad`, before MCLibs is enabled. `MCPackageRuntime.jarFolder` is the one place that names the folder.

## Consequences

- Tokens and version files of 0.21.0 and older are not read. A person sets them once more.
