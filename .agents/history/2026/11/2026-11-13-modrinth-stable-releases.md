---
name: 2026-11-13 Modrinth Stable Releases
description: Task record for making MCPackage take only the newest Modrinth version of type release (never beta or alpha) when it installs, updates or checks a plugin, through release 0.11.0.
tags:
  - agents/history
  - area/tasks
date: 2026-11-13
---

# 2026-11-13 Modrinth Stable Releases

**Status:** done

*Opened on project version 0.10.0; closed on 0.11.0.*

## Goal

A server that installs or updates a plugin from Modrinth gets a stable build. Modrinth tags
every version `release`, `beta` or `alpha`, and MCPackage took the newest version whatever
its type, so a beta or alpha published after the last release was installed as the latest.

## Objective

* `ModrinthProvider#latestVersion` answers the newest version whose `version_type` is
  `release`, among the versions for the Bukkit-family loaders (already filtered).
* A project with no release version fails with `NOT_FOUND`, naming the newest beta or alpha,
  rather than falling back to an unstable build.
* Asking for an exact version (`/package install modrinth <project> <version>`, the AI
  tools' `version`) still finds a beta or alpha: the owner named it.
* `/package install`, `/package update`, update checks and the check-version tool all
  follow, because each one goes through `latestVersion`.
* `./gradlew build` passes; Publish and Release are green on 0.11.0.

## Decisions taken while the owner was away

| Question | Choice |
|---|---|
| No release version at all | Fail with `NOT_FOUND`; never fall back to beta or alpha. |
| Exact version requested | Unfiltered: a named version is the owner's choice. |
| Missing `version_type` | Counted as `release`; Modrinth always sends the field. |
| Game version filter | Not added: Bukkit plugins rarely list every game version they run on, so it would hide working builds. |
| Hangar snapshot channels | Out of scope (Modrinth only was asked); reported as a follow-up. |
| Version | `0.11.0`: install and update pick different builds, a behaviour change. |

## Tasks

| # | Title | Branch | PR |
|---|---|---|---|
| 1 | Record the plan | `plan/modrinth-stable-releases` | #47 |
| 2 | Take only Modrinth release versions as latest | `fix/modrinth-stable-releases` | #48 |
| 3 | Release 0.11.0 | `release/0.11.0` | #49 |

## Progress

### Task 1 — plan/modrinth-stable-releases

Record opened. Nothing built yet.

### Task 2 — fix/modrinth-stable-releases

* `ModrinthProvider#latestVersion` takes the first listed version whose `version_type` is
  `release`; with none it fails `NOT_FOUND`, naming the newest beta or alpha. Downloads
  with no version go through the same lookup.
* `ModrinthProvider#version` (an exact version) is unchanged and still finds betas.
* Tests: newest release chosen over a newer beta and alpha; a beta-only project refused.
* `wiki/platforms.md` documents the stable-only rule.

### Task 3 — release/0.11.0

`project-version` 0.11.0, `wiki/logs/0/11/0/CHANGELOG.md`, record closed.
