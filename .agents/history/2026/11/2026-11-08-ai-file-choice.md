---
name: 2026-11-08 AI File Choice
description: Task record for letting the configured AI choose which file /package install and /package update download, with the installed check first and only outdated packages sent to the AI.
tags:
  - agents/history
  - area/tasks
date: 2026-11-08
---

# 2026-11-08 AI File Choice

**Status:** done

## Goal

`/package install` and `/package update` stop guessing a version's jar with
`PackageVersion#jar()` (the first `.jar`) and ask the configured AI model which file fits
this server — for example the Folia, Paper or Spigot build of a plugin that ships one per
server type — while spending as few AI tokens and API calls as possible.

## Objective

* `/package install` reads the state record first. A project already recorded is
  **skipped** (not failed) before any provider or AI call.
* For a project not installed, the release is fetched once, and when it has more than
  one `.jar` the AI picks the file from the list, given the server type.
* `/package update` runs in two phases. Phase 1 checks every record with
  `latestVersion()` and `isNewer()` and keeps only the outdated ones. Phase 2 sends the
  outdated packages with more than one `.jar` to the AI in **one** request, and downloads
  each chosen file into the update folder. Up-to-date packages never reach the AI.
  `/package update check` makes no AI call.
* The AI call goes through the existing `HttpTransport`; its answer is parsed with
  `Json` / `JsonNode`. All of it lives in `common` with no platform import.
* `./gradlew build` passes; Publish and Release green on the release.

## Detail

* **Config.** `config.yml` has no `agents.model`; the text model is `agents.text` (the
  request's name) and the key is `agents.token`, both `global` by default and resolved
  against MCAgents by `AgentsSettings` / `MCAgentsGlobal` as today. The endpoint is
  MCAgents' `openrouter.url` when MCAgents is installed, otherwise
  `https://openrouter.ai/api/v1`; no new config key.
* **Server type.** `PlatformSupport` gains `serverType()` (`Folia`, `Paper`, `Spigot`),
  sent with the Minecraft version from `Server#getBukkitVersion()`.
* **Token savings.** Only `.jar` files are offered. A version with exactly one `.jar`
  needs no choice, so it skips the AI. One request covers every package in an update.
  The prompt is compact JSON; `temperature` 0 and a small `max_tokens`.
* **Robust answers.** The reply may be fenced or wrapped in prose: the first `{` to the
  last `}` is parsed. A choice naming a file not in the list is ignored.
* **Degrading.** With no key or model resolved, or when the AI call fails or answers
  nothing usable, the old `PackageVersion#jar()` pick is used and the report says the AI
  was not used and why, so the commands keep working without MCAgents.
* **Unchanged.** The AI download tools already name `target_file`; they never call the
  selector. Providers still never guess.

## Decisions

The owner was away and asked for the recommended option at every fork.

* Fall back to the first `.jar` (with a note) rather than failing when the AI is not
  configured or unreachable — the commands worked without MCAgents before.
* Skip the AI when a version has a single `.jar`.
* An already-installed project is reported as skipped, not as a failure.
* Release as **0.7.0** (new behaviour, no breaking change).

## Tasks

| # | Title | Branch | Files / areas | PR |
|---|---|---|---|---|
| 1 | Plan and task record | `plan/ai-file-choice` | `.agents/memory/` | #29 |
| 2 | AI file selector | `feat/ai-file-selector` | `common/ai`, `bukkit` wiring, `PlatformSupport` | #30 |
| 3 | AI choice in `/package install` | `feat/install-ai-choice` | `InstallService`, `InstallTarget`, `InstallReport`, wiki | #31 |
| 4 | Two-phase `/package update` | `feat/update-ai-choice` | `UpdateService`, wiki | #32 |
| 5 | Release 0.7.0 | `release/0.7.0` | `gradle.properties`, `wiki/logs/0/7/0/` | #33 |

## Progress

### Task 1 — plan/ai-file-choice

Wrote this record.

### Task 2 — feat/ai-file-selector

Added `common.ai`: `AiSettings` (endpoint, model, key; `configured()` rejects MCAgents'
`openrouter_api_key` placeholder), `FileChoice`, `FileSelection`, `FileSelector` (with
`none(reason)`), `JarChoices` (jars only; one jar needs no choice) and
`OpenRouterFileSelector` (one POST to `{url}/chat/completions` through `HttpTransport`,
compact JSON prompt keyed `1…n`, reply read from first `{` to last `}`, unlisted files
dropped, never fails). `PlatformSupport#serverType()` (Folia/Paper/Spigot),
`AgentsSettings.Global#url()` and `MCAgentsGlobal#url()` (MCAgents `openrouter.url`).
`MCPackageRuntime` builds the selector (model/key resolved per request, at least a 60 s
timeout) and carries it; the services take it in tasks 3 and 4.

### Task 3 — feat/install-ai-choice

`InstallService#install` reads `PackageStates#find()` before the provider lookup; an
installed project returns `InstallReport.skipped(...)` (new `skipped` component, 9-arg
constructor kept; `hasFailures()` false) with no HTTP or AI call. `InstallTarget.choose`
takes the `FileSelector`: named file as before, else one jar as is, else the AI's pick,
else the first jar with the AI's note; the note rides in the report message. The AI
download tool no longer prefixes a skipped report with "Error:". `MCPackageRuntime`
passes the selector. Wiki: commands (install bullets) and configuration (what `text` and
`token` are used for). Tests: skip-before-request, AI choice offers jars only, fallback,
single jar asks nothing.

### Task 4 — feat/update-ai-choice

`UpdateService#update` is two-phase. Phase 1 (`check`) runs `latestVersion()` +
`isNewer()` per record, sequentially, and returns a `Check` that is either a finished
entry (up to date, skipped, failed) or outdated. `check` mode maps outdated to
`AVAILABLE` and stops — no AI call. Phase 2 (`apply`) builds one `FileChoice` per
outdated package whose new version has more than one jar (with its installed file name),
calls the selector once, then downloads sequentially in record order: one jar as is, the
AI's pick, or the first jar with the reason. `MCPackageRuntime` passes the selector.
Wiki: commands (update row and bullet). Test: one AI call, only the outdated package,
the chosen jar staged under the installed name.

### Task 5 — release/0.7.0

`project-version` → 0.7.0, `wiki/logs/0/7/0/CHANGELOG.md`, and the PR column. Record
closed.
