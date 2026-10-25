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

`mcseere.mcpackage.*` grants all of them. The [AI tools](ai-tools.md) check the same
nodes.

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

## Reports and logs

The sender gets the run's summary and one line per item. The run is then appended to
`plugins/MCPackage/logs/{yyyy-MM-dd}.md`:

```markdown
## 14:02:11 — update (by Console)

Two plugins were updated and wait for a restart; Geyser failed because Hangar is rate
limited, so run /package update again later.

### Report

Checked 3 package(s): 2 updated, 0 available, 0 up to date, 1 failed, 0 skipped. Restart the server to apply the updates.

- Modrinth luckperms (LuckPerms.jar): 5.4.139 -> 5.4.140 — updated: staged in the update folder, applies on the next restart
- …

_Entry written by MCAgents._
```

With MCAgents installed and `agent.write_logs: true`, the agent writes the opening
paragraph as the server, without tools, from the report alone. The report itself is
always kept beneath it, and without an agent the entry is the report with a note saying
why.
