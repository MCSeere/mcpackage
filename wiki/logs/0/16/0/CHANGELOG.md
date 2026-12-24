# Changelog: 0.16.0

**Released:** 2026-12-24

MCPackage can tell you when a newer version exists.

## Added

- `/mcpackage version check` tells you whether a newer version of MCPackage exists. It needs
  `mcseere.mcpackage.version`, which operators have by default.
- MCPackage makes the same check once after every server start and writes the result to the
  server log.

## Changed

- Needs MCLibs 0.5.0 or newer.
- Reads GitHub and GitLab through the new git provider of MCLibs.

## Upgrading

Update MCLibs to 0.5.0 or newer together with MCPackage, then restart. Data and existing commands
and permissions did not change. `config.yml` did not change.
