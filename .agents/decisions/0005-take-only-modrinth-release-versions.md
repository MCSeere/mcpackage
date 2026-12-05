---
name: 0005 Take Only Modrinth Release Versions
description: MCPackage treats only Modrinth versions of type release as the latest, never beta or alpha.
tags:
  - agents/decision
  - area/providers
date: 2026-11-13
status: accepted
related:
  - "[[package-platforms]]"
  - "[[2026-11-13-modrinth-stable-releases]]"
---

# 0005 Take Only Modrinth Release Versions

## Context

Modrinth tags each version `release`, `beta` or `alpha`. Taking the newest whatever its type installed a beta or alpha published after the last release.

## Decision

`ModrinthProvider#latestVersion` answers the newest version whose `version_type` is `release`. A project with no release version fails with `NOT_FOUND`.

## Consequences

- Asking for an exact version still finds a beta or alpha, because the owner named it.
- `/package install`, `/package update`, update checks and the check-version tool all follow, because each goes through `latestVersion`.

## Evidence

- `common/src/main/java/io/github/mcseere/mcpackage/common/provider/ModrinthProvider.java`
- [[2026-11-13-modrinth-stable-releases]]
