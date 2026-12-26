---
name: Version Files
description: One text file per plugin says what a server runs, and the shared database holds the newest versions.
tags:
  - agents/history
date: 2026-12-26
related:
  - "[[0011-version-files-and-newest-versions]]"
---

# Version Files

- `VersionNotes`, `NoteText`, `PluginNote`, `NoteService`, `AgentNoteReader`, `LatestVersions`, `NewestVersions` and `SaveVersionsTool` are new. `PackageStateStore`, `CentralPackageStates`, `ServerId` and `PlatformType.stateFile` are gone.
- `MCPackageProvider.saveVersions` is new. `UpdateReport` has a list `unclear`.
- MCLibs 0.12.0 and build-logic 0.6.0. The jar holds the LICENSE.
