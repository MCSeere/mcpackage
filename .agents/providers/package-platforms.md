---
name: Package Platforms
description: The five plugin sources MCPackage can search and download from, the provider class for each, and where their settings live.
tags:
  - agents/domain
  - area/providers
related:
  - "[Add a Package Platform](../skills/add-package-platform/SKILL.md)"
  - "[[module-boundaries]]"
source-paths:
  - api/src/main/java/io/github/mcseere/mcpackage/api/model/PlatformType.java
  - common/src/main/java/io/github/mcseere/mcpackage/common/provider/
  - bukkit/src/main/java/io/github/mcseere/mcpackage/bukkit/DefaultSettings.java
updated: 2026-12-26
---

# Package Platforms

MCPackage resolves plugin jars from five platforms. Each is one `PlatformType` constant, one provider in `common` and one row of `PackageTools.PLATFORMS` in `tools`.

## Structure

| Platform id | Provider | Default API base URL |
|---|---|---|
| `github` | `GitHostProvider` | `https://api.github.com` |
| `gitlab` | `GitHostProvider` | `https://gitlab.com/api/v4` |
| `modrinth` | `ModrinthProvider` | `https://api.modrinth.com/v2` |
| `hangar` | `HangarProvider` | `https://hangar.papermc.io/api/v1` |
| `spigotmc` | `SpigotMCProvider` | `https://api.spigotmc.org/simple/0.2/index.php` |

## Key Concepts

- `AbstractProvider` owns file choice and writing the jar. `AbstractHttpProvider` adds the settings and requests of a platform read over its own API. `GitHostProvider` serves GitHub and GitLab through the MCLibs `GitHost`.
- `ProviderRegistry.create` switches over `PlatformType` exhaustively, so a new constant fails the build until it is registered.
- A provider raises `ProviderException` with a `Reason` on failure; `HttpErrors.explained` converts the failures of the MCLibs clients.
- What a server runs is in `VersionNotes`, one text file per plugin; the newest versions are in the shared database behind `LatestVersions`: [[0011-version-files-and-newest-versions]]. `PackageStates` blocks, so `InstallService`, `UpdateService`, `UninstallService`, `RecordService`, `NoteService` and `ToolAccess` leave the calling thread before anything reads it.
- Each platform has a `platforms.{id}` block (`enabled`, `base_url`) in `DefaultSettings`.
- `TokenProvider` looks up the token of each request by platform and project, from `PlatformTokens` of MCLibs, and keeps one provider per token: [[0012-tokens-and-files-in-mclibs]].

## Rules and Invariants

- Modrinth's latest version is taken from `release` versions only, never beta or alpha ([[0005-take-only-modrinth-release-versions]]).
- A jar is only written after `JarIntegrity` compared it with the size and checksum of the platform. GitLab and SpigotMC list none, and `DownloadCheck` tells the person. The digest of a GitHub asset is read by `GitHostProvider.publishedHash`, because the MCLibs `GitAsset` has no field for it.
- A jar is only fetched over `https`, and a link inside a web page is never followed.
- A downloaded jar is read through its zip directory, never as a stream, so a zip bomb is not unpacked.
- `UpdateApplier` checks a download in `update/incoming/` first. A jar of another plugin never reaches `update/`.
- A token is never logged or shown, and goes only to addresses under the platform's `base_url`.
- Adding a platform follows [Add a Package Platform](../skills/add-package-platform/SKILL.md).
