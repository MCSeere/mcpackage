---
name: publish-release
description: Publish the api, common and bukkit modules and create the GitHub release through a release branch. Use only when the owner approves a release.
metadata:
  tags: agents/skill area/release
  related: "release-workflows gradle-build-rules"
  updated: "2026-12-14"
---

# Publish a Release

Publishes the library modules and tags the version when a `release/{version}` pull request merges into `master`.

## When to Use

- The owner approved a release and the new `project-version`.

## Prerequisites

- Owner approval for the version change.
- A green `./gradlew build` ([Build and Test MCPackage](../build-and-test/SKILL.md)).

## Steps

1. Branch from `master` as `release/{version}`.
2. Set `project-version` in `gradle.properties`. Change no other version key.
3. Add `wiki/logs/{Major}/{Minor}/{Patch}/CHANGELOG.md`, the layout used by existing versions. The Release workflow attaches it as the release notes.
4. Commit as `chore(release): release {version}` and open a pull request into `master`.
5. After the merge, `.github/workflows/publish.yml` publishes `mcpackage-api`, `mcpackage-common` and `mcpackage-bukkit` and tags `v{version}`, then `.github/workflows/release.yml` creates the GitHub release with `MCPackage-{version}.jar`.
6. To retry a failed release, run the Publish workflow with `workflow_dispatch` on `master`.

## Verification

- The Publish and Release runs are green.
- Tag `v{version}` exists and the release carries the changelog and the jar.

## Troubleshooting

> [!failure] Publish stops without publishing
> The shared workflow stops when tag `v{version}` already exists or when `{version}` differs from the merged `project-version` ([[release-workflows]]).

## Related

- [[release-workflows|Release Workflows]]
