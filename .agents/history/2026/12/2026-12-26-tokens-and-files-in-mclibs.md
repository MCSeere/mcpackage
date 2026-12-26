---
name: Tokens and Files in MCLibs
description: Platform tokens from the shared table of MCLibs, and no files in the folder of MCPackage.
tags:
  - agents/history
date: 2026-12-26
related:
  - "[[0012-tokens-and-files-in-mclibs]]"
---

# Tokens and Files in MCLibs

- `TokenProvider` and `PlatformTokenSource` look up the token of each request. `ProviderRegistry.create` takes addresses and the token source.
- `VersionNotes` runs on `LocalData.files`, the staged jars are in `plugins/MCLibs/mcpackage/`.
- `platforms.*.token` left `settings.yml` and `PackageConfig`. MCLibs 0.13.0 is the minimum.
