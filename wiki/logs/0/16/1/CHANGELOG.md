# Changelog: 0.16.1

**Released:** 2026-12-24

This release only changes how MCPackage is built. The plugin works as before.

## Changed

- `plugin.yml` and `config.yml` are in the `bukkit` module, which now builds the jar. The
  `platforms/engine` module is gone.

## Upgrading

Replace the jar and restart. Data, configuration, commands and permissions did not change.
