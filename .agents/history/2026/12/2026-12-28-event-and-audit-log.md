---
name: Event and Audit Log
description: MCPackage writes its changes to the event and audit log of MCLibs.
tags:
  - agents/history
date: 2026-12-28
---

# Event and Audit Log

The owner asked for a detailed log in every plugin, as MCMultiverse and MCRealm have one.

- `PluginLogs.enable` of MCLibs 0.14.0 records commands, menus, warnings, the start and the stop, and adds `/mcpackage log`, behind `mcseere.mcpackage.log`.
- `PackageLog` writes the report of every operation once it has ended. `MCPackageProvider` hands each operation through it.
- MCLibs 0.14.0 is needed now.

## Tests

- `PackageLogTest` compares the entries of every operation.
- The descriptor tests know the new node.

## Verification

- `./gradlew build` passed on 2026-12-28. Not run on a live server.
