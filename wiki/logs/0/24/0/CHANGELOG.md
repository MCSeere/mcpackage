# Changelog: 0.24.0

**Released:** 2027-01-01

MCPackage needs MCLibs 0.15.0 and has no `settings.yml` anymore.

## Changed

- The AI key and models are set once for every plugin: `/mclibs settings set MCLibs agents.text <model>`.
- The default settings are in the code of the plugin. The settings you changed stay in the database.

## Upgrading

Stop the server, replace the jar and update MCLibs and every MCEngine plugin at the same time. Models and keys that you set for MCPackage alone no longer count, so set them once for MCLibs.
