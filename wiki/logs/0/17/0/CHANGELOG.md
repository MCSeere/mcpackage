# Changelog: 0.17.0

**Released:** 2026-12-24

MCPackage now needs MCLibs 0.6.0. The plugin works as before.

## Changed

- MCLibs tells which server software runs, so MCPackage no longer detects it itself. The AI
  still gets the server type when a release has several jars.

## Upgrading

Update MCLibs to 0.6.0 first, then replace the MCPackage jar and restart. Data, configuration,
commands and permissions did not change.
