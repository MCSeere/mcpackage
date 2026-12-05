---
name: 2026-12-05 Update Agent Docs
description: Rebuilt the agent docs of mcpackage into the domain, skill, state, decision and history layout.
tags:
  - agents/history
  - area/agent-docs
date: 2026-12-05
related:
  - "[[maintain-agent-docs]]"
---

# 2026-12-05 Update Agent Docs

## Summary

Reorganized `AGENTS.md` and `.agents/` into domain folders, skills, state, decisions and history. Docs only: no code, build or version change.

## Changes

- `.gitignore`: re-include `.agents/build/`.
- `AGENTS.md`: rewritten as the entry summary and index.

## Verification

- `./gradlew build`: not run.
- Duplicate name, frontmatter, wikilink and `AGENTS.md` link checks: pass.

## Agent Docs Updated

- Created: [[package-platforms]], [[gradle-build-rules]], [[release-workflows]], [[maintain-agent-docs]], [[build-and-test]], [[publish-release]], [[project-status]], [[open-work]], [[known-issues]], [[decisions-index]] with records 0001 to 0005, [[history-index]].
- Moved and rewritten: [[repository-map]] (from `wiki/context/`), [[permission-nodes]] (from `rules/`).
- Updated in place: [[module-boundaries]].
- Updated skills: [[add-subcommand]], [[add-config-key]], [[add-package-platform]], [[add-tool-operation]].
- Migrated task records from `.agents/memory/tasks/` into history: [[2026-10-27-mcpackage-bootstrap]], [[2026-10-27-agent-driven-downloads]], [[2026-10-27-agents-config]], [[2026-10-27-log-removal]], [[2026-10-27-central-state]], [[2026-10-30-plugin-refactor]], [[2026-11-08-gradle-plugin-adoption]], [[2026-11-08-ai-file-choice]], [[2026-11-08-static-jar-names]], [[2026-11-09-uninstall-command]], [[2026-11-12-tool-permissions]], [[2026-11-13-modrinth-stable-releases]], [[2026-11-13-disabled-default]], [[2026-11-14-softdepend-universe]].
- Removed: `.agents/index/` (replaced by `AGENTS.md`) and the emptied `rules/`, `memory/`, `wiki/context/` folders.

## Follow-ups

- [ ] Review the pull request, tracked in [[open-work]].
