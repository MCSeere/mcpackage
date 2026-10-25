# AGENTS.md

This repository is the **MCPackage plugin**: a Gradle multi-project build (`api`,
`common`, `tools`, `bukkit`, `platforms:*`) that ships one universal jar for SpigotMC,
PaperMC and FoliaMC. It discovers, version-checks, resolves dependencies for and
downloads plugin jars from GitHub, GitLab, Modrinth, Hangar and SpigotMC, and exposes
each of those operations to MCAgents as an AI tool.

## Before any work

1. Read this file.
2. Read the project instructions the owner keeps for every thread (plan, branch, commit,
   pull request, versioning). They are not copied into this repository.
3. Read [`.agents/index/root-index.md`](.agents/index/root-index.md) and route from it.
4. Read [`.agents/index/memory-index.md`](.agents/index/memory-index.md) and load the
   records whose scope matches the request, so work continues instead of restarting.

## Standing rules

* `api` and `common` are pure Java: no Bukkit, Paper, Folia or MCAgents type.
* `tools` is pure Java and binds to MCAgents by reflection only.
* Every `/mcpackage` subcommand and every tool requires a node under `mcseere.mcpackage`.
* Never change `project-version` without the owner's approval. A release ships from a
  `release/{version}` branch.
* Working plans live in `.agents/plans/`, which git ignores. Never commit them.
* Never record an assistant or tool session link in a file, commit, branch or PR.
* No `INDEX.md` anywhere.
