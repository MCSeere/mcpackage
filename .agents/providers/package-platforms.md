---
name: Package Platforms
description: The five plugin sources MCPackage can search and download from, the provider class for each, and where their settings and state files live.
tags:
  - agents/domain
  - area/providers
related:
  - "[Add a Package Platform](../skills/add-package-platform/SKILL.md)"
  - "[[module-boundaries]]"
source-paths:
  - api/src/main/java/io/github/mcseere/mcpackage/api/model/PlatformType.java
  - common/src/main/java/io/github/mcseere/mcpackage/common/provider/
  - platforms/engine/src/main/resources/config.yml
updated: 2026-12-05
---

# Package Platforms

MCPackage resolves plugin jars from five platforms. Each is one `PlatformType` constant, one provider in `common` and one tool package in `tools`.

## Structure

| Platform id | Provider | Tool package | Default API base URL | State file |
|---|---|---|---|---|
| `github` | `GithubProvider` | `tools/github/` | `https://api.github.com` | `github.json` |
| `gitlab` | `GitlabProvider` | `tools/gitlab/` | `https://gitlab.com/api/v4` | `gitlab.json` |
| `modrinth` | `ModrinthProvider` | `tools/modrinth/` | `https://api.modrinth.com/v2` | `modrinth.json` |
| `hangar` | `HangarProvider` | `tools/hangar/` | `https://hangar.papermc.io/api/v1` | `papermc.json` |
| `spigotmc` | `SpigotMCProvider` | `tools/spigotmc/` | `https://api.spigotmc.org/simple/0.2/index.php` | `spigotmc.json` |

## Key Concepts

- `AbstractHttpProvider` owns file choice and writing the jar. `ProviderRegistry.create` switches over `PlatformType` exhaustively, so a new constant fails the build until it is registered.
- A provider raises `ProviderException` with a `Reason` on failure.
- Installed package records are kept per platform in the state files above. With `database.type: central` they go to the central server through `CentralPackageStates`; the default is `file`.
- Each platform has a `platforms.{id}` block (`enabled`, `base_url`, `token`) in `config.yml`. The four `config.yml` copies under `platforms/` stay identical.

## Rules and Invariants

- Modrinth's latest version is taken from `release` versions only, never beta or alpha ([[0005-take-only-modrinth-release-versions]]).
- A token is never logged or shown.
- Adding a platform follows [Add a Package Platform](../skills/add-package-platform/SKILL.md).
