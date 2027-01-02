# AI tools

When MCAgents is running, MCPackage registers its tools under the
category `mcpackage`: five operations on each of five platforms, one that saves the versions this server runs, and four on the recorded plugins. MCPackage uses
MCAgents 9.0.0 or newer through the interface MCLibs defines; without MCAgents nothing is
registered and the commands keep working.

| Class | Tool name | Permission |
|---|---|---|
| `DiscoveryTool` | `mcpackage_{platform}_discovery` | `mcseere.mcpackage.search` |
| `CheckVersionTool` | `mcpackage_{platform}_check_version` | `mcseere.mcpackage.search` |
| `DependencyTool` | `mcpackage_{platform}_dependency` | `mcseere.mcpackage.search` |
| `DownloadTool` | `mcpackage_{platform}_download` | `mcseere.mcpackage.install` |
| `RecordTool` | `mcpackage_{platform}_record` | `mcseere.mcpackage.install` |
| `SaveVersionsTool` | `mcpackage_save_versions` | `mcseere.mcpackage.update` |
| `ListInstalledTool` | `mcpackage_list_installed` | `mcseere.mcpackage.list` |
| `UninstallTool` | `mcpackage_uninstall` | `mcseere.mcpackage.uninstall` |
| `CheckUpdatesTool` | `mcpackage_check_updates` | `mcseere.mcpackage.update` |
| `UpdateTool` | `mcpackage_update` | `mcseere.mcpackage.update` |

`{platform}` is `github`, `gitlab`, `modrinth`, `hangar` or `spigotmc`. The classes live in
`io.github.mcseere.mcpackage.tools`, one per operation, and those with `{platform}` are built once per platform. Arguments:

| Operation | Arguments |
|---|---|
| Discovery | `query` (required); `limit`, 1 to 25, default 10. On SpigotMC `query` is the numeric author id. |
| Check version, dependency | `project` (required), as [Platforms](platforms.md) describes; `version`, left out for the newest. |
| Download | As check version, plus `target_file` (required): the exact name of one file the check-version tool listed. |
| Record | `project`, `version` and `file_name` (all required): the values the download answer gives. |
| Save versions | `plugins` (required), a list with `name` and `version`, and `platform` and `project` when they are known. |
| Uninstall | `platform` and `project` (both required). |
| List installed, check updates, update | None. |

## Who may use them

* **The server** — the console, or a job MCAgents runs for the server — may use every
  tool.
* **A player** may use a tool only while online and holding its permission, checked on
  the player's own thread.
* **Anyone else**, such as an unknown caller type, is refused.

The download, record, uninstall and update tools change what the server runs, so MCAgents asks the person to
confirm each call first. Text the AI read somewhere, such as chat or a project description,
can therefore not install or remove a plugin on its own.

## What they do

* Discovery, check version and dependency only read. Check version lists every file
  attached to the version, by name, and compares it with what MCPackage installed;
  dependency marks each dependency installed or not on this server.
* Download fetches exactly the `target_file` the agent chose — never a guessed jar — and
  places it as `/package install` does: into `plugins/`, loaded on the next restart,
  never over an existing file, and never when a jar in `plugins/` already declares the
  same plugin name, whichever platform it came from. A name the version does not list is answered with the
  files it has. It does **not** write a record; its answer ends with the values to
  pass to the record tool.
* Record writes the file of the plugin in `installed/` so `/package update` keeps it
  current. The jar must already be in `plugins/` and `file_name` must be a plain `.jar`
  name. A project already recorded is replaced, not added again, so recording twice
  never duplicates an entry.
* List installed, uninstall, check updates and update work as `/package list`, `/package uninstall`,
  `/package update check` and `/package update` do.
* Save versions writes the versions a person names, one [file per plugin](configuration.md#which-versions-this-server-runs).
  It takes the platform and project from the earlier file or from another server when nobody names them, and its answer lists the plugins that still lack them.
* A failure — a missing project, a rate limit, a disabled platform, a download that is
  not a jar — is answered as `Error: …`, so the AI can tell the player what happened.

A typical install is check version → choose a file → download with `target_file` →
record. `/package install` has no agent, so it picks the version's jar and records it in
one step.

## Permissions

Every tool has a permission node. MCAgents only offers a player the
tools they are OP for or hold the node of, so nobody spends tokens on a tool they cannot
use, and checks the node again when the tool runs. The server caller is never
restricted.

| Tool | Node | Default |
|---|---|---|
| `mcpackage_<platform>_discovery` | `mcseere.mcpackage.search` | `op` |
| `mcpackage_<platform>_check_version` | `mcseere.mcpackage.search` | `op` |
| `mcpackage_<platform>_dependency` | `mcseere.mcpackage.search` | `op` |
| `mcpackage_<platform>_download` | `mcseere.mcpackage.install` | `op` |
| `mcpackage_<platform>_record` | `mcseere.mcpackage.install` | `op` |
| `mcpackage_save_versions` | `mcseere.mcpackage.update` | `op` |
| `mcpackage_list_installed` | `mcseere.mcpackage.list` | `op` |
| `mcpackage_uninstall` | `mcseere.mcpackage.uninstall` | `op` |
| `mcpackage_check_updates` | `mcseere.mcpackage.update` | `op` |
| `mcpackage_update` | `mcseere.mcpackage.update` | `op` |
