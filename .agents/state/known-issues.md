---
name: Known Issues
description: Known bugs, limitations, and technical debt currently present in the mcpackage repository.
tags:
  - agents/state
updated: 2026-12-26
---

# Known Issues

## No pull request build in CI ^no-pr-ci

- **Where:** `.github/workflows/`
- **Symptom:** Only `publish.yml` and `release.yml` exist, so nothing builds or tests a pull request.
- **Workaround:** Run `./gradlew build` locally ([Build and Test MCPackage](../skills/build-and-test/SKILL.md)).
- **Evidence:** [[release-workflows]]

## A tag number unlike the version of the jar updates again and again ^tag-unlike-jar-version

- **Where:** `VersionNumbers`, `RecordSync` in `common`
- **Symptom:** When the release tag is `build-55` and the jar declares `2.0`, the record is rewritten to `2.0` and every update run offers `build-55` again.
- **Workaround:** None. A fix needs the version of the jar in the note (`PluginNote`).

## The routes of the central server for package records are unused ^central-routes-unused

- **Where:** `/api/mcpackage` in `MCEngine/server-axum`
- **Symptom:** Since 0.21.0 no version of MCPackage calls them.
- **Workaround:** None needed. They can go with the next release of the server.
