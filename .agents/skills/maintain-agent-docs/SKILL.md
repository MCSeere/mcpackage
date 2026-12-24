---
name: maintain-agent-docs
description: How the agent docs of mcpackage are organized and how to keep them current after every task. Use at the start and end of any task that changes this repository.
metadata:
  tags: agents/skill area/agent-docs
  related: "project-status open-work history-index"
  updated: "2026-12-24"
---

# Maintain Agent Docs

Keeps `AGENTS.md` and `.agents/**` accurate whenever this repository changes.

## When to Use

- At the start and end of every task in this repository.
- When a module, command, provider, workflow or dependency changes.

## Prerequisites

- Audience: `AGENTS.md` and everything under `.agents/` are written for AI agents. Human documentation stays in `README.md` and `wiki/` (`commands.md`, `configuration.md`, `ai-tools.md`, `platforms.md`, `installation.md`, `logs/`). Do not copy it into `.agents/`.
- Scope: these docs cover only `mcpackage`. Describe the MCAgents integration only at contract level, with no links into another repository.
- `skills/{skill-id}/SKILL.md` holds the guides for developers of other plugins. The docs website publishes every file there, so only the public contract goes in.

## Folder Map

| Folder | Content |
|--------|---------|
| `.agents/architecture/` | Module boundaries and the repository map. |
| `.agents/permissions/` | Permission node rules. |
| `.agents/providers/` | The package platforms and their providers. |
| `.agents/build/`, `.agents/ci/` | Gradle build rules and the release workflows. |
| `.agents/skills/{skill-name}/SKILL.md` | Procedures, one folder per skill. |
| `.agents/state/` | `project-status.md`, `open-work.md`, `known-issues.md`. |
| `.agents/history/` | `history-index.md` and `{YYYY}/{MM}/{YYYY-MM-DD}-{slug}.md`. |
| `.agents/decisions/` | `decisions-index.md` and `{NNNN}-{slug}.md`. |

`.agents/plans/` is local scratch, ignored by `.gitignore`, and never committed. `.agents/build/` is re-included in `.gitignore` because `**/build/` is otherwise ignored.

## Rules

- Every skill, in `skills/` and `.agents/skills/`, does one job and can be followed with only its own `SKILL.md`: facts are written in it, and links are optional extras under "Related".
- When a function of `MCPackageProvider` is added, changed or removed, the `skills/` file that shows it changes in the same commit.
- File names are lowercase kebab-case and unique across all of `.agents/`.
- Inside `.agents/` link with wikilinks by file name, such as `[[module-boundaries]]`. In `AGENTS.md` use relative Markdown links only.
- Every file starts on line 1 with frontmatter: `name`, then `description`, then optional `tags`, `related` (quoted wikilinks), `source-paths`, `updated`, plus `date` and `status` for history and decisions.
- Give every file exactly one type tag: `agents/entry`, `agents/overview`, `agents/domain`, `agents/skill`, `agents/state`, `agents/history` or `agents/decision`.

## Steps

1. Read `AGENTS.md`, [[project-status]], [[open-work]] and [[known-issues]], then the docs whose `source-paths` cover the files you will change.
2. While working, update the affected domain doc, skill and the `AGENTS.md` repository map as soon as they become inaccurate.
3. When you start unfinished work, add it to [[open-work]]. When you finish an item or fix an issue, remove it from [[open-work]] or [[known-issues]].
4. Record a significant technical choice as the next `{NNNN}-{slug}.md` in `.agents/decisions/` and list it in [[decisions-index]].
5. At the end, write `.agents/history/{YYYY}/{MM}/{YYYY-MM-DD}-{slug}.md` and add it to the top of [[history-index]].
6. Update [[project-status]] (snapshot, health, Last Change) and the `updated` date of every file you changed.
7. Check that file names are unique, every file has frontmatter, every wikilink resolves and every link in `AGENTS.md` resolves.

## Verification

```bash
find .agents -name '*.md' -exec basename {} \; | sort | uniq -d
for f in AGENTS.md $(find .agents -name '*.md' -not -path '.agents/plans/*'); do head -n1 "$f" | grep -qx -- '---' || echo "$f"; done
```

Both commands print nothing when the docs are consistent.

## Related

- [[project-status|Project Status]]
- [[history-index|History Index]]
