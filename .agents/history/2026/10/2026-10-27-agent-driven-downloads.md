---
name: 2026-10-27 Agent Driven Downloads
description: Task record for moving the tools into platform packages, letting the agent pick the downloaded file, and adding explicit record tools.
tags:
  - agents/history
  - area/tasks
date: 2026-10-27
---

# 2026-10-27 Agent Driven Downloads

**Status:** done — merged through release 0.2.0

## Goal

The AI agent, not a guess in the provider, decides which file of a release is
downloaded, and records an install in the state file explicitly, with the tool classes
grouped by platform.

## Objective

* Every `{Prefix}*Tool` lives in `io.github.mcseere.mcpackage.tools.{platform}`; the
  bases and helpers stay in `io.github.mcseere.mcpackage.tools`.
* Check-version answers list every file of a version; download tools require
  `target_file`, passed through `PackageToolPort#install`, `InstallService#install` and
  `IPlatformProvider#download`, and every provider fetches exactly that file or fails.
* Five `mcpackage_{platform}_record` tools (`project`, `version`, `file_name`, node
  `mcseere.mcpackage.install`) write the state file through `PackageToolPort#recordPackage`;
  the download tool no longer records, so the two never write the same install twice.
* `./gradlew build` passes; the chain merges in order and Publish/Release are green.

## Decisions taken while the owner was away

| Question | Choice |
|---|---|
| Who picks a file when there is no agent | `/package install` and `/package update` pick the version's jar themselves (`PackageVersion#jar`) and pass its name; providers never guess. |
| Does `/package install` still record | Yes, in one step: it has no agent to call the record tool. Only the tool path skips recording. |
| A `target_file` that is not listed | The download fails with `NOT_FOUND` and lists the files the version has. |
| What the record tool checks | The file name is a plain jar name and the jar is in `plugins/`. |
| Version | `0.2.0`: the `api` contract breaks, and a pre-1.0 break is a minor bump. |

## Tasks

| # | Title | Branch | PR |
|---|---|---|---|
| 1 | Task record | `chore/agent-driven-downloads-plan` | #9 |
| 2 | Tool namespaces | `refactor/tool-namespace` | #10 |
| 3 | Agent-chosen download file | `feat/target-file` | #11 |
| 4 | Record tools | `feat/record-tool` | #12 |
| 5 | Release | `release/0.2.0` | #13 |

## Progress

### Task 1 — chore/agent-driven-downloads-plan

* Added this record and its memory index row.
* Next: task 2 moves the platform tools into their packages.

### Task 2 — refactor/tool-namespace

* Moved the twenty `{Prefix}{Work}Tool` classes into `tools.github`, `tools.gitlab`,
  `tools.modrinth`, `tools.hangar` and `tools.spigotmc`, each with a `package-info.java`;
  the operation bases, `PluginTool`, `PackageTools`, `PackageToolPort`, `ToolAccess`,
  `ToolArguments`, `ToolCaller` and `MCAgentsToolAdapter` stay in `tools`.
* `PackageTools` imports the moved classes; tool names are unchanged. `wiki/ai-tools.md`
  names the packages.
* `:tools:build` and `:bukkit:compileJava` pass.
* Next: task 3 adds `target_file`.

### Task 3 — feat/target-file

* `api`: `IPlatformProvider#download(projectId, version, targetFile, directory, fileName)`;
  `PackageVersion#file(name)` (exact, then case-insensitive) and `#fileNames()`.
* `common`: `AbstractHttpProvider#locate` refuses a blank, unlisted or non-jar
  `targetFile` and names the version's files; each provider's `fetchFile(version, file)`
  fetches exactly that file (GitHub asset, GitLab link, Modrinth file, Hangar Paper file,
  SpigotMC page). `InstallService#install` takes `targetFile`; with none (the
  `/package install` command) it picks `PackageVersion#jar()` itself, as does
  `UpdateService`.
* `tools`: `PackageToolPort#install` takes `targetFile`; the download schema requires
  `target_file`; check-version lists every file with its size and marks non-jars.
* `bukkit`: the port passes `targetFile` through; `HandleInstall` passes none.
* Wiki: `platforms.md` gains *Which file is downloaded*; `ai-tools.md` documents
  `target_file`. 29 tests pass.
* Next: task 4 adds the record tools and stops the download tool recording.

### Task 4 — feat/record-tool

* `tools`: `AbstractRecordTool` (operation `record`, node `mcseere.mcpackage.install`,
  schema requiring `project`, `version`, `file_name`; refuses a file name that is not a
  plain jar name; logs each record) and `{Github,Gitlab,Modrinth,Hangar,SpigotMC}RecordTool`
  in their platform packages, registered in `PackageTools.all()` — twenty-five tools.
* `PackageToolPort#recordPackage(InstalledPackage)`; the Bukkit port checks the jar is in
  `plugins/` and delegates to `PackageStateStore#record`, which replaces a project's
  earlier record, so recording twice never duplicates it.
* Decoupled recording: `InstallService#install` takes `record`; the tool port passes
  false and the download answer names the record tool's arguments; `/package install`
  passes true. `InstallReport` carries the would-be record and whether it was written.
* Docs: `ai-tools.md`, `configuration.md`, README, installation page, plugin.yml
  comments and the wiki index say twenty-five tools. 31 tests pass.
* Next: the release task.

### Task 5 — release/0.2.0

* Set `project-version=0.2.0` and added `wiki/logs/0/2/0/CHANGELOG.md`.
* Filled the PR column. The chain merges in order #9 to #13; merging #13 runs Publish,
  which tags `v0.2.0`, then Release, which attaches `MCPackage-0.2.0.jar`.
