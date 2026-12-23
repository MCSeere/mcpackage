---
name: 2026-12-23 Shared Clients
description: Task record for moving the HTTP, JSON, version, GitHub and GitLab code to MCLibs; closes with release 0.13.0.
tags:
  - agents/history
  - area/providers
date: 2026-12-23
---

# Shared Clients

**Status:** done, merged through release 0.13.0

## Goal

One copy of the code that reads GitHub and GitLab. MCLibs 0.2.0 took over MCPackage's HTTP, JSON and version classes, so MCPackage keeps only what is about packages.

## Tasks

| # | Title | Branch | Scope |
|---|---|---|---|
| 1 | Use the MCLibs clients | `refactor/shared-clients` | `common`, `tools`, `bukkit` |
| 2 | Release 0.13.0 | `release/0.13.0` | version and changelog; minor, because published classes moved |

## Progress

### Task 1: refactor/shared-clients

- Removed `common.json`, `common.version` and the transport classes of `common.http`, with their tests; MCLibs has both.
- `GithubProvider` and `GitlabProvider` are one `GitHostProvider`. `AbstractHttpProvider` is split: `AbstractProvider` holds what every platform shares, `AbstractHttpProvider` the requests.
- A platform token goes only to addresses under its `base_url`. Before, a GitLab token was also sent to other sites that a release linked to.
- `./gradlew build` passes. `ProviderTest` covers every platform against fake answers.

### Task 2: release/0.13.0

- `project-version` is 0.13.0, with `wiki/logs/0/13/0/CHANGELOG.md`. Not run on a live server.
