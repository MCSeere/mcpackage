---
name: 2026-10-27 Log Removal
description: Task record for removing MCPackage's run log, now owned by MCLog, and shipping the nine-modality agents block.
tags:
  - agents/history
  - area/tasks
date: 2026-10-27
---

# 2026-10-27 Log Removal

**Status:** done — merged through release 0.4.0

## Goal

Logging moves to the new MCLog plugin (MCVassago/mclog), so MCPackage stops keeping a
log of its own, and its `agents` block follows the ecosystem's nine-modality layout.

## Objective

* No `logs/{date}.md` is written any more: `RunLogWriter`, `AgentLogAuthor`, the
  `agent.write_logs` key and the tool-run logging are gone, and nothing calls the agent
  to write an entry.
* `/package search|install|update` still send their report to the sender in chat, and
  the 25 AI tools are unchanged.
* `config.yml` (all four platform copies) carries `agents.token` plus `text`, `image`,
  `video`, `speech`, `decisions`, `embeddings`, `rerank`, `transcription`, `audio`,
  each `global`, and `AgentsSettings` reads them.
* `./gradlew build` passes; the chain merges in order and Publish/Release are green.

## Decisions taken while the owner was away

| Question | Choice |
|---|---|
| What "the logging system" is in MCPackage | The daily Markdown run log: `common.log.RunLogWriter`, `bukkit.report.AgentLogAuthor`, the logging half of `RunReporter`, `PackageToolPort#log`, `MCAgentsBridge#askAsServer` and `agent.write_logs`. MCPackage has no `AILog`, `insertLog` or log table; those named in the request belong to MCAgents' chat log, which MCAgentsChat uses, so they stay. |
| The chat report | Kept: it is the command's answer, not a log. |
| Old `logs/` folders on servers | Left alone; MCPackage just stops writing to them. |
| `agents.model` in an older config.yml | Still read, as the fallback for `agents.text`. |
| Version | `0.4.0`: a feature and a config key are removed; pre-1.0, so a minor bump. |

## Tasks

| # | Title | Branch | PR |
|---|---|---|---|
| 1 | Task record | `chore/log-removal-plan` | #17 |
| 2 | Remove the run log | `refactor/run-log-removal` | #18 |
| 3 | Nine-modality agents block | `chore/agents-modalities` | #19 |
| 4 | Release | `release/0.4.0` | #20 |

## Progress

### Task 1 — chore/log-removal-plan

* Added this record and its memory index row.
* Next: task 2 removes the run log.

### Task 2 — refactor/run-log-removal

* Deleted `common.log.RunLogWriter` (and its package), `bukkit.report.AgentLogAuthor`,
  `PackageToolPort#log`, `RunReport#markdown`, `MCAgentsBridge#askAsServer` and the
  `agent.write_logs` key in all four `config.yml`.
* `RunReporter` only sends the report to its sender; download and record tools no
  longer log. `MCPackageRuntime#create` no longer takes the bridge.
* Wiki (commands, configuration, ai-tools, installation), README and plugin.yml no
  longer mention `logs/`. `./gradlew build` passes.
* Next: task 3 moves the `agents` block to the nine modality keys.

### Task 3 — chore/agents-modalities

* All four `config.yml` ship `agents.token` plus `text`, `image`, `video`, `speech`,
  `decisions`, `embeddings`, `rerank`, `transcription`, `audio`, each `global`.
* `AgentsSettings` is now `(token, Map<Modality, String>)` with a `Modality` enum;
  `agents.model` from an older file is read as `text`. `MCAgentsGlobal#model(Modality)`
  tries a `getAgents{Modality}()` getter, then `agents.{modality}` in MCAgents'
  `config.yml`, then (text only) `getAgentsModel()` / `getDefaultModel()`.
* `AgentsSettingsTest` covers the nine modalities and the legacy key (5 tests).
* Next: the release task cuts 0.4.0.

### Task 4 — release/0.4.0

* Set `project-version=0.4.0` and added `wiki/logs/0/4/0/CHANGELOG.md`.
* Filled the PR column. The chain merges in order #17 to #20; merging #20 runs Publish,
  which tags `v0.4.0`, then Release, which attaches `MCPackage-0.4.0.jar`.
