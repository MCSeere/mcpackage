---
name: 2026-10-27 Central State
description: Task record for keeping MCPackage's installed package records on the central server (database.type central, the shared central_server block), through release 0.5.0.
tags:
  - agents/history
  - area/tasks
date: 2026-10-27
---

# 2026-10-27 Central State

**Status:** done — merged through release 0.5.0

## Goal

Every plugin on the network can keep its data on one central server
(MCEngine/server-expressjs) with `database.type: "central"` and a top-level `central_server`
block of the same shape everywhere. MCPackage's only data is its installed package records,
so they can live there too.

## Objective

* `database.type: file` (default, the state files) or `central`.
* `io.github.mcseere.mcpackage.common.central.CentralPackageStates` keeps the records under
  `/api/mcpackage/servers/{server id}/packages`, keyed by an id generated once in
  `server-id.txt`.
* `./gradlew build` passes, with a test against a local HTTP stub; the chain merges in order
  and Publish/Release are green.

## Decisions taken while the owner was away

| Question | Choice |
|---|---|
| Seam | `common.state.PackageStates`, an interface the file store and the central store both implement; the services and the runtime take the interface. |
| Blocking calls | Kept: the services already call the store off the server thread, and the file store blocks too. |
| Server identity | A UUID written once to `server-id.txt` in the data folder, rather than a config key nobody would fill in. |
| JSON | The module's own `common.json`, so `common` stays dependency-free. |
| Version | `0.5.0`: a new backend, no break. |

## Tasks

| # | Title | Branch | PR |
|---|---|---|---|
| 1 | Central state | `feat/central-state` | #21 |
| 2 | Release | `release/0.5.0` | #22 |
