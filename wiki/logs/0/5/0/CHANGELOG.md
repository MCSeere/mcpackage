# Changelog — 0.5.0

**Released:** 2026-10-27

Installed package records can live on the central server, so the network has one place listing
what each server runs.

## Added

- `database.type` — `file` (default, the per-platform state files as before) or `central` (#21).
- The top-level `central_server` block (`url`, `token`, `timeout_seconds`), the shape every
  plugin on the network shares (#21).
- `io.github.mcseere.mcpackage.common.central.CentralPackageStates`, which keeps the records
  under `/api/mcpackage/servers/{server id}/packages` on
  [`MCEngine/server-expressjs`](https://github.com/MCEngine/server-expressjs) 0.1.0 or later, and
  `ServerId`, which writes this server's id once to `server-id.txt` (#21).

## Changed

- The install and update services take `common.state.PackageStates`, which the file store and
  the central store both implement (#21).
