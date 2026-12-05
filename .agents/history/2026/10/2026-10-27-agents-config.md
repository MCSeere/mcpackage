---
name: 2026-10-27 Agents Config
description: Task record for the agents block (model and token, global by default) that resolves against MCAgents' own agents.model and agents.token.
tags:
  - agents/history
  - area/tasks
date: 2026-10-27
---

# 2026-10-27 Agents Config

**Status:** done — merged through release 0.3.0

## Goal

MCPackage's agent work runs on a model and an OpenRouter key chosen in its own
`config.yml`, and by default shares whatever MCAgents is configured with, so the
owner sets the model and key once for the whole server.

## Objective

* `config.yml` (all four platform copies) carries `agents.model: global` and
  `agents.token: global`.
* `AgentsSettings` reads the block; a `global` value resolves at runtime from
  MCAgents' `getAgentsModel()` / `getAgentsToken()` (MCAgents 6.2.0) by
  reflection, with no compile dependency on MCAgents.
* `MCAgentsBridge#askAsServer` sends the agent log prompt with the resolved model
  and key.
* `./gradlew build` passes; the chain merges in order and Publish/Release are green.

## Decisions taken while the owner was away

| Question | Choice |
|---|---|
| What `global` resolves against | MCAgents 6.2.0's public `getAgentsModel()` / `getAgentsToken()` on its plugin class, looked up on every call. |
| MCAgents older than 6.2.0 | Fall back to the provider's `getDefaultModel()` / `getServerApiKey()`, which give the same values. |
| A non-global value | Used as written; the model is lower-cased (`{platform}/{model}`). |
| `agent.write_logs` | Kept: it still switches agent-written log entries on and off. |
| Version | `0.3.0`: a new configuration block, no break. |

## Tasks

| # | Title | Branch | PR |
|---|---|---|---|
| 1 | Task record | `chore/agents-config-plan` | #14 |
| 2 | Agents block with global fallback | `feat/agents-config` | #15 |
| 3 | Release | `release/0.3.0` | #16 |

## Progress

### Task 1 — chore/agents-config-plan

* Added this record and its memory index row.
* Next: task 2 adds the `agents` block and its resolution.

### Task 2 — feat/agents-config

* `bukkit.config.AgentsSettings` reads `agents.model` / `agents.token` (default
  `global`, model lower-cased); `MCAgentsGlobal` resolves `global` from MCAgents'
  `getAgentsModel()` / `getAgentsToken()`, falling back to the provider's
  `getDefaultModel()` / `getServerApiKey()` on MCAgents older than 6.2.0.
* `PackageConfig` carries the settings; `AgentLogAuthor` passes them to
  `MCAgentsBridge#askAsServer`, which now builds an `AICredential` with the resolved
  model and key and calls `continueChat(AICredential, List, String)`.
* All four `config.yml` copies gain the `agents` block; `wiki/configuration.md`
  documents it. `bukkit` gained JUnit and `AgentsSettingsTest` (4 tests).
* Next: the release task.

### Task 3 — release/0.3.0

* Set `project-version=0.3.0` and added `wiki/logs/0/3/0/CHANGELOG.md`.
* Filled the PR column. The chain merges in order #14 to #16; merging #16 runs Publish,
  which tags `v0.3.0`, then Release, which attaches `MCPackage-0.3.0.jar`.
