# Changelog — 0.11.2

**Released:** 2026-11-14

A patch release. Every platform `plugin.yml` lists MCMultiverse and MCRealm under
`softdepend`, so when either is installed it enables before MCPackage. Neither is required,
and MCPackage does not call either of them.

## Changed

- Every platform `plugin.yml` (engine, spigotmc, papermc, foliamc) lists `MCMultiverse`
  and `MCRealm` under `softdepend`, keeping `MCAgents` (#54).

## Upgrading

Drop in the new jar. No config, storage, command or permission change.
