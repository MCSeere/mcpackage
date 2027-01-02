# MCSeere (`mcpackage`)

**The Intelligent AI-Powered Package Manager for Minecraft Servers**

`mcpackage` (developed under the MCSeere organization) is an AI-driven package manager
and updater for Minecraft server plugins. It discovers plugins, checks their versions,
resolves their dependencies and downloads them from GitHub, GitLab, Modrinth, Hangar
(PaperMC) and SpigotMC, and it hands every one of those operations to
[MCAgents](https://github.com/MCPaimon/mcagents) as an AI tool.

## Project Overview

* **Platform:** [github.com](https://github.com)
* **Organization:** [MCSeere](https://github.com/MCSeere)
* **Repository:** [mcpackage](https://github.com/MCSeere/mcpackage)

## Core Features

*   **One universal jar.** `MCPackage.jar` runs on SpigotMC, PaperMC and FoliaMC and
    detects the server at startup.
*   **Multi-platform support.** Search, version checks, dependency resolution and
    downloads for GitHub, GitLab, Modrinth, Hangar and SpigotMC.
*   **AI tools.** Thirty MCAgents tools, one per platform and operation and five on the server's plugins, registered
    when MCAgents is installed. MCAgents is optional.
*   **Safe by default.** `/package` (alias of `/mcpackage`) needs a `mcseere.mcpackage.*`
    permission for every subcommand, downloads never overwrite a running plugin, and
    updates apply on the next restart.
*   **Reports.** Every run is reported to whoever started it. Server-wide logging lives
    in [MCLog](https://github.com/MCVassago/mclog).

## Configuration & State Management

The system separates authentication from state management.

*   MCLibs holds the tokens of GitHub, GitLab, Modrinth and Hangar for all plugins: `/mclibs token set`. Tokens are only
    ever sent to their own platform.
*   **What a server runs** is in one text file per plugin, kept in the database of MCLibs on that server. Tell the AI your
    versions in `/package chat` and it writes them. The database holds only the newest version of each plugin, so
    one server that updated never hides the old version of another.

## Ask the AI

`/mcpackage ask <text>` asks the AI one question, and `/mcpackage chat` starts a conversation. The AI gets only the tools of MCPackage that you
may use, so an answer costs few tokens. Operators can change settings this way too. It needs MCAgents and MCAgentsChat. See
[Ask the AI](wiki/commands.md#ask-the-ai) and [the settings](wiki/configuration.md).

## Documentation

| Page | Covers |
|---|---|
| [Installation](wiki/installation.md) | Requirements, the jar to install, building from source. |
| [Configuration](wiki/configuration.md) | Every setting and the version files. |
| [Commands](wiki/commands.md) | `/package` subcommands, permissions and reports. |
| [Platforms](wiki/platforms.md) | How each platform addresses a project and what it supports. |
| [AI tools](wiki/ai-tools.md) | The MCAgents tools and who may use them. |

## Developer API

Other plugins use `MCPackageProvider` from `io.github.mcseere:mcpackage-common`, loaded from
Bukkit's `ServicesManager`: search the platforms, read versions and dependencies, install,
uninstall and update plugins, and read the installed records. It checks no permission, so a
plugin that changes something for a player must check that player.

## Skills

[`skills/`](skills/) holds one short guide for each job another plugin has with MCPackage, such as
installing a plugin. Each file is complete on its own, for developers and AI agents.

## License

MCPackage is open core. You may use, change and sell it under the
[MCSeere Open Core License](LICENSE), which is the MIT License with one added condition: if
you build on it, fork it, distribute it or sell it, say where the original comes from and
link to <https://github.com/MCSeere/mcpackage>.
[Read what this means](https://mcengine.github.io/license/).
