---
name: Known Issues
description: Known bugs, limitations, and technical debt currently present in the mcpackage repository.
tags:
  - agents/state
updated: 2026-12-05
---

# Known Issues

## No pull request build in CI ^no-pr-ci

- **Where:** `.github/workflows/`
- **Symptom:** Only `publish.yml` and `release.yml` exist, so nothing builds or tests a pull request.
- **Workaround:** Run `./gradlew build` locally ([[build-and-test]]).
- **Evidence:** [[release-workflows]]
