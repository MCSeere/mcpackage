---
name: Agent Entry File
description: Summary of the MCPackage repository and the links an agent follows to its detailed files.
---

# MCPackage

MCPackage is a plugin package manager for SpigotMC, PaperMC and FoliaMC, shipped as one
universal jar. It searches, version-checks, resolves dependencies for and downloads plugin
jars from GitHub, GitLab, Modrinth, Hangar and SpigotMC, and exposes each operation to
MCAgents as an AI tool.

## Modules

`api` (contracts and models), `common` (providers and services), `tools` (AI tools),
`bukkit` (shared server core), `platforms:spigotmc`, `platforms:papermc`,
`platforms:foliamc` and `platforms:engine` (the universal jar). Details are in the
[Repository Map](.agents/wiki/context/repository-map.md).

## Start here

1. Read [`.agents/index/root-index.md`](.agents/index/root-index.md) and route from it.
2. Read [`.agents/index/memory-index.md`](.agents/index/memory-index.md) and load the
   records that match the request.

## Navigation

| Topic | File |
|---|---|
| Layout, modules, commands, version | [Repository Map](.agents/wiki/context/repository-map.md) |
| What each module may reference | [Module Boundaries](.agents/architecture/module-boundaries.md) |
| Command and AI tool permissions | [Permission Nodes](.agents/rules/permission-nodes.md) |
| Step-by-step repository tasks | [Skills Index](.agents/index/skills-index.md) |
| Prior task records | [Memory Index](.agents/index/memory-index.md) |
| Human documentation | [Project Wiki Index](.agents/index/project-wiki-index.md) |

Branching, commits, pull requests and the plan workflow follow the owner's shared
conventions and are not restated in this repository.
