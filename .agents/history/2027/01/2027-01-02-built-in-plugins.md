---
name: Built-In Plugins
description: Release 0.26.0, MCPackage records itself and MCLibs.
tags:
  - agents/history
date: 2027-01-02
---

# Built-In Plugins

MCPackage and MCLibs are on the server before MCPackage can install anything, so `/package update` never saw them. `BuiltInPlugins` writes their version files from the jars on every start and reload, and `UninstallService` refuses both.
