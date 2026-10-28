# Commands

`/mcpackage`, alias `/package`. Every subcommand needs its own permission, and every
permission defaults to `op`. `/package` alone runs `help`.

| Command | Permission | Does |
|---|---|---|
| `/package help` | `mcseere.mcpackage.help` | Lists the subcommands the sender may use. |
| `/package search [platform] <query>` | `mcseere.mcpackage.search` | Searches every enabled platform, or one. |
| `/package install <platform> <project> [version]` | `mcseere.mcpackage.install` | Installs a plugin into `plugins/`; it loads on the next restart. |
| `/package update [check]` | `mcseere.mcpackage.update` | Downloads newer versions of every recorded plugin into the update folder; `check` only reports them. |
| `/package reload` | `mcseere.mcpackage.reload` | Rereads `config.yml`. |

`mcseere.mcpackage.*` grants all of them. The command itself declares
`mcseere.mcpackage.command` (default `op`), which every node above grants as a child, so a
sender holding none of them never sees `/package` in chat completion. Tab completion and
`help` only offer the subcommands the sender holds. The [AI tools](ai-tools.md) check the
same nodes for the calling player.

| Node | Default | Why |
|---|---|---|
| `mcseere.mcpackage.command` | `op` | Lets a sender run `/package` at all; granted by every node below. |
| `mcseere.mcpackage.help` | `op` | Lists the plugin's admin surface. |
| `mcseere.mcpackage.search` | `op` | Spends the server's platform tokens and rate limits. |
| `mcseere.mcpackage.install` | `op` | Writes a jar the server will run. |
| `mcseere.mcpackage.update` | `op` | Replaces running plugins on the next restart. |
| `mcseere.mcpackage.reload` | `op` | Rereads the server's configuration. |

`{platform}` is `github`, `gitlab`, `modrinth`, `hangar` (or `papermc`) or `spigotmc`. How
each one names a project is in [Platforms](platforms.md). SpigotMC searches by numeric
author id only, so a search across every platform asks it only when the query is a
number.

## How a run behaves

* **It runs in the background.** The command answers at once and the platforms are asked
  off the server thread, so a slow platform never stalls the server.
* **Anyone can start it.** A player, the console, or an agent dispatching the command in
  the background; the report goes back to whichever sender ran it.
* **It never touches a running plugin.** An install that would overwrite a file in
  `plugins/` is refused and the jar is left in `plugins/MCPackage/downloads/`. An update
  is written to the server's update folder under the plugin's current file name, which
  the server swaps in on its next restart.
* **It checks dependencies.** An install lists what the new plugin depends on and names
  any required plugin the server lacks.
* **One failure does not stop the rest.** A platform that is rate limited or down is
  reported on its own line.

## Reports

The sender gets the run's summary and one line per item, up to thirty lines. MCPackage
keeps no log of its own; server-wide logging is [MCLog](https://github.com/MCVassago/mclog)'s
job.
