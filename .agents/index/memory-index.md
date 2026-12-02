---
name: Memory Index
description: Index of MCPackage's task records, which an agent reads to continue work instead of restarting it.
---

# Memory Index

**Scope:** `.agents/memory/`
**Parent:** [root-index](root-index.md)

## Tasks

| File | Purpose |
|---|---|
| [`../memory/tasks/mcpackage-bootstrap.md`](../memory/tasks/mcpackage-bootstrap.md) | Record of the initial build of MCPackage, task by task, through release 0.1.0. |
| [`../memory/tasks/agent-driven-downloads.md`](../memory/tasks/agent-driven-downloads.md) | Record of the platform tool packages, agent-chosen download files and record tools, through release 0.2.0. |
| [`../memory/tasks/agents-config.md`](../memory/tasks/agents-config.md) | Record of the `agents` block (model and token, `global` by default) resolved against MCAgents, through release 0.3.0. |
| [`../memory/tasks/log-removal.md`](../memory/tasks/log-removal.md) | Record of removing the run log (moved to MCLog) and the nine-modality `agents` block, through release 0.4.0. |
| [`../memory/tasks/central-state.md`](../memory/tasks/central-state.md) | Record of keeping installed package records on the central server (`database.type: central`), through release 0.5.0. |
| [`../memory/tasks/plugin-refactor.md`](../memory/tasks/plugin-refactor.md) | Record of tightening command permissions and splitting the oversized classes, through release 0.6.0. |
| [`../memory/tasks/gradle-plugin-adoption.md`](../memory/tasks/gradle-plugin-adoption.md) | Record of moving the root build onto the shared `io.github.mcengine.build-logic` convention plugin; closes with release 0.6.1. |
| [`../memory/tasks/tool-permissions.md`](../memory/tasks/tool-permissions.md) | Record of giving every AI tool a permission node for MCAgents to filter by; closes with release 0.10.0. |
| [`../memory/tasks/ai-file-choice.md`](../memory/tasks/ai-file-choice.md) | Record of letting the configured AI choose the file `/package install` and `/package update` download, through release 0.7.0. |
| [`../memory/tasks/static-jar-names.md`](../memory/tasks/static-jar-names.md) | Record of static jar names, MCPackage's own update folder with its swap, and syncing records with each jar's version, through release 0.8.0. |
| [`../memory/tasks/uninstall-command.md`](../memory/tasks/uninstall-command.md) | Record of `/package uninstall` and the check that never installs a plugin twice from another platform, through release 0.9.0. |
| [`../memory/tasks/modrinth-stable-releases.md`](../memory/tasks/modrinth-stable-releases.md) | Record of taking only Modrinth `release` versions as the latest, never beta or alpha, through release 0.11.0. |
| [`../memory/tasks/disabled-default.md`](../memory/tasks/disabled-default.md) | Record of shipping the plugin with `enable: false` by default; closes with release 0.11.1. |
| [`../memory/tasks/softdepend-universe.md`](../memory/tasks/softdepend-universe.md) | Record of listing MCMultiverse and MCRealm under `softdepend` in every `plugin.yml`; closes with release 0.11.2. |
