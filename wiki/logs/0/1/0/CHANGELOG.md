# Changelog — 0.1.0

**Released:** 2026-10-25

The first release of MCPackage, an AI-powered package manager and updater for Minecraft
servers. It discovers plugins, checks their versions, resolves their dependencies and
downloads them from GitHub, GitLab, Modrinth, Hangar and SpigotMC, and gives each of
those operations to MCAgents as an AI tool. One universal `MCPackage` jar runs on
SpigotMC, PaperMC and FoliaMC; MCAgents is optional.

## Added

- The multi-project build: the published library modules `api` (`mcpackage-api`),
  `common` (`mcpackage-common`) and `bukkit` (`mcpackage-bukkit`), the unpublished
  `tools` module, the `platforms/spigotmc`, `platforms/papermc` and `platforms/foliamc`
  bootstraps, and `platforms/engine`, which shades the universal jar (#2).
- Publish and Release callers of the shared `MCEngine/actions` workflows, run when a
  `release/{version}` pull request merges (#3).
- `IPlatformProvider` and the package models in `api`, and the `GithubProvider`,
  `GitlabProvider`, `ModrinthProvider`, `HangarProvider` and `SpigotMCProvider` in
  `common`, with readable errors for missing projects, rate limits and refused tokens (#4).
- The per-platform state files (`github.json`, `gitlab.json`, `modrinth.json`,
  `spigotmc.json`, `papermc.json`), the search, install and update services, and the
  daily run log `logs/{date}.md` (#4).
- Twenty MCAgents tools, `{Prefix}{Work}Tool` for each of the five platforms and
  discovery, version check, dependency and download, registered by reflection when
  MCAgents runs and gated by `mcseere.mcpackage.search` or `mcseere.mcpackage.install`
  (#5).
- `/mcpackage`, alias `/package`, with `help`, `search`, `install`, `update` and
  `reload`, each behind its own `mcseere.mcpackage.*` node; every run reports to its
  sender and is logged, with MCAgents writing the entry when it is installed (#6).
- The wiki: [installation](../../../../installation.md),
  [configuration](../../../../configuration.md), [commands](../../../../commands.md),
  [platforms](../../../../platforms.md) and [AI tools](../../../../ai-tools.md) (#7).

## Notes

- Downloads never replace a running plugin: installs land in `plugins/` only when the
  file name is free, and updates wait in the server's update folder until a restart.
- SpigotMC has no download API; a resource behind a browser check or hosted elsewhere is
  reported with its page so it can be fetched by hand.
