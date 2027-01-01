---
name: Code Defaults
description: settings.yml moved into DefaultSettings and the shared AI models of MCLibs are used, version 0.24.0.
tags:
  - agents/history
date: 2027-01-01
---

# Code Defaults

- The defaults are `DefaultSettings.YAML`, passed to `PluginSettings.load`; `settings.yml` is gone.
- The `agents` settings are gone; `AgentsConfig.shared()` reads the ones MCLibs keeps for every plugin.
- Needs MCLibs 0.15.0. Version 0.24.0.
