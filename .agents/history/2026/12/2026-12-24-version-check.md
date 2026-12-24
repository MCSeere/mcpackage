---
name: Plugin Class and Version Check
description: Left only start and stop in the plugin class, with the API in the provider.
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
