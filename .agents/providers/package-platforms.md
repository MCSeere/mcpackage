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
updated: 2026-12-24
---

# Package Platforms

MCPackage resolves plugin jars from five platforms. Each is one `PlatformType` constant, one provider in `common` and one row of `PackageTools.PLATFORMS` in `tools`.

## Structure

| Platform id | Provider | Default API base URL | State file |
|---|---|---|---|
| `github` | `GitHostProvider` | `https://api.github.com` | `github.json` |
| `gitlab` | `GitHostProvider` | `https://gitlab.com/api/v4` | `gitlab.json` |
| `modrinth` | `ModrinthProvider` | `https://api.modrinth.com/v2` | `modrinth.json` |
| `hangar` | `HangarProvider` | `https://hangar.papermc.io/api/v1` | `papermc.json` |
| `spigotmc` | `SpigotMCProvider` | `https://api.spigotmc.org/simple/0.2/index.php` | `spigotmc.json` |

## Key Concepts

- `AbstractProvider` owns file choice and writing the jar. `AbstractHttpProvider` adds the settings and requests of a platform read over its own API. `GitHostProvider` serves GitHub and GitLab through the MCLibs `GitHost`.
- `ProviderRegistry.create` switches over `PlatformType` exhaustively, so a new constant fails the build until it is registered.
- A provider raises `ProviderException` with a `Reason` on failure; `HttpErrors.explained` converts the failures of the MCLibs clients.
- Installed package records are kept per platform in the state files above. With `database.type: central` they go to the central server through `CentralPackageStates`; the default is `file`. `PackageStates` blocks, so `InstallService`, `UpdateService`, `UninstallService`, `RecordService` and `ToolAccess` leave the calling thread before anything reads it.
- Each platform has a `platforms.{id}` block (`enabled`, `base_url`, `token`) in `config.yml`.

## Rules and Invariants

- Modrinth's latest version is taken from `release` versions only, never beta or alpha ([[0005-take-only-modrinth-release-versions]]).
- A token is never logged or shown, and goes only to addresses under the platform's `base_url`.
- Adding a platform follows [Add a Package Platform](../skills/add-package-platform/SKILL.md).
