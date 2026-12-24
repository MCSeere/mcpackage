---
name: Plugin Class and Version Check
description: Only start and stop left in the plugin class, and a version check from the repository tags.
tags:
  - agents/history
date: 2026-12-24
---

# Plugin Class and Version Check

## Plugin Class

- `MCPackagePlugin` holds only the calls of the server. `MCPackageLifecycle` starts and stops the parts, as the plugin class did before.
- `MCPackagePlugin` also keeps `onLoad`, one call to `StagedUpdates`: staged jars must be in place before the server loads the other plugins.
- `GitHostProvider` creates its readers through `MCLibsGitProvider`.
- Compiles against MCLibs 0.5.0, which a server now needs.

## Version Check

- `/mcpackage version check`, node `mcseere.mcpackage.version` (op), and one check after every server start. Both come from `PluginVersions.enable` of MCLibs, called once the command is registered.
- The running version is `version` of `plugin.yml`, which Gradle fills from `project-version`. The repository is `website` of `plugin.yml`. No Java file names a version.
