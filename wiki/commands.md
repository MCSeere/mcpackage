# Commands

`/mcpackage`, alias `/package`. Every subcommand needs its own permission, and every
permission but those of `ask` and `chat` defaults to `op`. `/package` alone runs `help`.

| Command | Permission | Does |
|---|---|---|
| `/package help` | `mcseere.mcpackage.help` | Lists the subcommands the sender may use. |
| `/package search [platform] <query>` | `mcseere.mcpackage.search` | Searches every enabled platform, or one. |
| `/package list` | `mcseere.mcpackage.list` | Lists the recorded plugins. |
| `/package install <platform> <project> [version]` | `mcseere.mcpackage.install` | Installs a plugin into `plugins/`; it loads on the next restart. |
| `/package uninstall <platform> <project>` | `mcseere.mcpackage.uninstall` | Uninstalls a plugin MCPackage recorded: its record goes now, its jar when the server stops. |
| `/package update [check]` | `mcseere.mcpackage.update` | Downloads newer versions of every recorded plugin into the update folder, the AI choosing the jar where there are several; `check` only reports them. |
| `/package reload` | `mcseere.mcpackage.reload` | Rereads the settings. |
| `/package version check` | `mcseere.mcpackage.version` | Checks for a newer version of MCPackage itself, see [Version check](#version-check). |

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
| `mcseere.mcpackage.list` | `op` | Shows what the server runs. |
| `mcseere.mcpackage.uninstall` | `op` | Removes a plugin from the next restart. |
| `mcseere.mcpackage.update` | `op` | Replaces running plugins on the next restart. |
| `mcseere.mcpackage.reload` | `op` | Rereads the server's configuration. |
| `mcseere.mcpackage.version` | `op` | Asks GitHub for the newest version of MCPackage. |

`{platform}` is `github`, `gitlab`, `modrinth`, `hangar` (or `papermc`) or `spigotmc`. How
each one names a project is in [Platforms](platforms.md). SpigotMC searches by numeric
author id only, so a search across every platform asks it only when the query is a
number.

## Ask the AI

| Command | Permission | What it does |
| --- | --- | --- |
| `/mcpackage ask <text>` | `mcseere.mcpackage.ask` | Asks the AI one question or gives it one task. |
| `/mcpackage chat [text]` | `mcseere.mcpackage.chat` | Starts a conversation. Write in the chat, and type `exit` to end it. |

These need MCAgents and MCAgentsChat. The AI gets only the tools of this plugin that you may use yourself, so an answer
costs few tokens. It asks before it changes something, as your `/agents mode` says. Wait for an answer before you send
the next message. Everyone has both permissions, but the AI installs or removes plugins only for a player who may do it.
Changing settings also needs `mcseere.mcpackage.settings`, which operators have.

## Event and audit log

MCPackage writes what happens to the log of MCLibs. `/mcpackage log events` shows it, and `/mcpackage log audit` shows who changed what.
Both need `mcseere.mcpackage.log`, which operators have. Whoever has it can also ask the AI, with `/mcpackage ask`.

| Entry | Log | What it says |
| --- | --- | --- |
| `updates.checked` | event | A check for updates ended: how many plugins were checked, updated, available, failed or not known. |
| `package.updated` | audit | An update was staged or failed: the version before and after, and why it failed. |
| `package.installed` | audit | A plugin was installed, skipped or failed: the platform, the project, the version and the file. |
| `package.uninstalled` | audit | A plugin was removed, or why not. |
| `package.recorded` | audit | A jar in the folder was recorded. |
| `version.saved` | audit | A person or the AI told the version of a plugin. |

Every use of a command, every menu a player opens, every use of an AI tool, each changed setting, failed and slow
database calls, warnings, the start and the stop are written too. The log never holds chat, passwords, tokens, keys,
addresses, coordinates or items. [The log of every plugin](https://github.com/MCEngine/mclibs/blob/master/wiki/guides/logs.md)
explains the filters and how long entries are kept.

## How a run behaves

* **It runs in the background.** The command answers at once and the platforms are asked
  off the server thread, so a slow platform never stalls the server.
* **Anyone can start it.** A player, the console, or an agent dispatching the command in
  the background; the report goes back to whichever sender ran it.
* **Jar names carry no version.** A jar is saved as its plugin's own name — the `name:`
  in its `plugin.yml` or `paper-plugin.yml`, such as `MCAgents.jar` — or, when it declares
  none, as the platform's file name with the version stripped (`Econ-2.0.1.jar` →
  `Econ.jar`). Which version is installed is known only from the
  [file of the plugin](configuration.md#which-versions-this-server-runs).
* **It never touches a running plugin.** An install that would overwrite a file in
  `plugins/` is refused and the jar is left in `plugins/MCLibs/mcpackage/downloads/`. An update
  is written to `plugins/MCLibs/mcpackage/update/` under the plugin's static name. A record still
  named after an older, versioned file is renamed by the same update.
* **MCPackage swaps its own updates.** Bukkit only applies jars from `plugins/update/`, so
  MCPackage moves each staged jar into `plugins/` itself, replacing the file of that name
  and deleting any other jar that declares the same plugin (the old versioned file). It
  does so when the server stops, after the plugins have released their jars, and again
  when MCPackage loads, for anything a crash left behind. Either way the new version runs
  from the next start. A locked file is logged and stays staged for the next try.
* **An install checks what is installed first.** A project MCPackage already recorded is
  skipped before any platform request or AI call; replacing it is `/package update`'s job.
* **A plugin is never installed twice, from any platform.** Platforms name one plugin
  differently, so once the download is staged MCPackage reads the `name:` its jar
  declares and compares it, case ignored, with every jar in `plugins/`. When one matches —
  installed from another platform, or put there by hand — the install is skipped, the
  report names where the plugin came from, the download is deleted and nothing is
  recorded. To switch platforms, `/package uninstall` the old one first.
* **A download is checked.** The report says whether the jar matched the checksum the
  platform lists, see [Platforms](platforms.md#how-a-jar-is-checked).
* **An install is all or nothing.** When the record cannot be written, the jar is taken out
  of `plugins/` again and the install fails.
* **An update stays with its plugin.** A new jar that declares another plugin name is
  discarded. A record whose jar is neither in `plugins/` nor staged is skipped, so a record
  alone never brings a jar.
* **MCPackage and MCLibs are recorded from the start**, as GitHub releases of
  `MCSeere/mcpackage` and `MCEngine/mclibs`, so `/package update` covers them. Neither can be
  uninstalled with MCPackage. A source you name for one of them is kept. Update MCLibs
  together with the plugins that need it.
* **An uninstall takes effect on the next start.** `/package uninstall` only accepts a
  project recorded on the platform named (it says which platform records it when another
  one does). The record is removed first — if that fails, nothing else changes — then any
  update staged for the jar is discarded and a marker is written to
  `plugins/MCLibs/mcpackage/uninstall/`. The server holds every plugin jar open while it runs, so
  the jar is deleted, together with every other jar that declares the same plugin name, by the same passes that apply updates: when the server stops, and
  again when MCPackage loads. The plugin keeps running until then. Tab completion offers
  the recorded projects. A plugin installed by hand is not
  MCPackage's to uninstall.
* **The AI chooses between jars.** When the release has one `.jar`, that is the file.
  When it has several — a Folia, a Paper and a Spigot build, say — the `agents.text` model of MCLibs
  is told the server type and Minecraft version and the jar names, and picks one; the
  report says it did. Nothing but the jar names is sent. Without a key or model, or when
  the model answers nothing usable, the first jar is taken and the report says why. See
  [Configuration](configuration.md#the-agents-key-and-models).
* **An update trusts the jar over the record.** Before anything is checked, each recorded
  jar in `plugins/` is opened and its `version:` read. When its number differs from the record —
  the jar was replaced by hand — the record is rewritten to the jar's version and the
  report says so, then the check runs from there. A jar with an update already staged is
  left alone. `check` does this too.
* **An update never trusts another server.** Which version runs here is in a [file of this
  server](configuration.md#which-versions-this-server-runs). When another server that shares the database updated a
  plugin, this one still sees its own old version. After an update the file is updated too.
* **An update checks first and asks the AI once.** Every record is checked against its
  platform's latest version; only the outdated ones go on, and `check` stops there. Only a file in your own words is read by the AI before that. Of those, the ones whose new version has more than one jar are sent to the
  model together in a single request, each with the file name it runs as now, and the
  chosen jars are downloaded. Up-to-date plugins are never sent.
* **It checks dependencies.** An install lists what the new plugin depends on and names
  any required plugin the server lacks.
* **One failure does not stop the rest.** A platform that is rate limited or down is
  reported on its own line.

## Reports

The sender gets the run's summary and one line per item, up to thirty lines. MCPackage
keeps no log of its own; server-wide logging is [MCLog](https://github.com/MCVassago/mclog)'s
job.

## Version check

`/mcpackage version check` compares the running version with the newest `v{version}` tag of
[MCSeere/mcpackage](https://github.com/MCSeere/mcpackage) and tells you the result. The plugin does the same
once after every server start, and writes the result to the server log. A `/reload` does not
repeat it. The command needs `mcseere.mcpackage.version`, which operators have by default.
