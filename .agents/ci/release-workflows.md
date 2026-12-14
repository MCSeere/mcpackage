---
name: Release Workflows
description: The two GitHub Actions workflows of MCPackage, Publish and Release, what triggers them and what they produce.
tags:
  - agents/domain
  - area/ci
related:
  - "[Publish a Release](../skills/publish-release/SKILL.md)"
  - "[[gradle-build-rules]]"
source-paths:
  - .github/workflows/publish.yml
  - .github/workflows/release.yml
updated: 2026-12-05
---

# Release Workflows

Both workflows delegate their steps to the shared `MCEngine/actions` reusable workflows. No workflow runs on ordinary pushes or pull requests.

## Structure

| File | Name | Trigger | Effect |
|---|---|---|---|
| `.github/workflows/publish.yml` | Publish | A pull request into `master` closes merged from a `release/` branch, or `workflow_dispatch` | Reads `project-version`, stops if tag `v{version}` exists, otherwise builds, tests, publishes the library modules and only then tags. |
| `.github/workflows/release.yml` | Release | `workflow_run` of Publish completed successfully (`release/**` or `master`), or `workflow_dispatch` with an optional `tag` input | Builds `MCPackage-{version}.jar` from `platforms/engine` and attaches it to the GitHub release, using `wiki/logs/{Major}/{Minor}/{Patch}/CHANGELOG.md` as the notes. |

## Rules and Invariants

- Only a merged `release/{version}` pull request publishes, and the shared workflow checks that `{version}` equals the merged `project-version`.
- A failed Publish run leaves no tag, so it can be retried with `workflow_dispatch` on `master`.
