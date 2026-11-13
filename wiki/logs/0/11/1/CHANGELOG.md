# Changelog — 0.11.1

**Released:** 2026-11-13

A patch release. A fresh MCPackage install starts switched off, so the server owner sets
up storage before it first runs.

## Changed

- Every platform `config.yml` ships `enable: false`, with a comment to set up `database`
  and `central_server` first (#51).
- A `config.yml` with no `enable` key is read as `false` (#51).

## Upgrading

Drop in the new jar. An installed server keeps its own `config.yml` and its
`enable: true`, so nothing changes. On a new server, set up `database`, set
`enable: true`, and restart.
