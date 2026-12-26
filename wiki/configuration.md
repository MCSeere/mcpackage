# Configuration

MCPackage has no `config.yml`. MCLibs keeps the settings of every plugin in one database, and all servers that
share this database have the same settings. Without any setup, MCPackage runs on the defaults below.

There are two ways to change a setting:

* **Ask the AI:** `/mcpackage chat` or `/mcpackage ask <text>`, such as "show 10 search results". This needs MCAgents and
  MCAgentsChat, and the node `mcseere.mcpackage.settings`, which operators have. The AI never gets a password, token or key:
  you type it in the chat when you are asked, and it goes straight into the database, encrypted.
* **By command:** `/mclibs settings set MCPackage <setting> <value>`, in the game or in the console, for operators. `/mclibs settings get
  MCPackage` shows every setting. A password, token or key is set with `/mclibs settings secret MCPackage <setting>`: you type it
  after the command, when you are asked.

A change counts after `/mcpackage reload` or a restart. [Settings of every plugin](https://github.com/MCEngine/mclibs/blob/master/wiki/guides/settings.md)
explains how servers share settings, the key file, and settings of one server only.

| Key | Default | Meaning |
|---|---|---|
| `http.timeout_seconds` | `30` | How long one platform request may take (at least 5). |
| `search.limit` | `5` | The most results per platform `/package search` shows (1 to 25). |
| `latest` | empty | The newest version of each plugin that any server found. MCPackage writes it; see [below](#which-versions-this-server-runs). |
| `agents.{modality}` | `global` | The model for `text`, `image`, `video`, `speech`, `decisions`, `embeddings`, `rerank`, `transcription` and `audio`; see [The agent's key and models](#the-agents-key-and-models). |
| `agents.token` | `global` | The API key the agent spends; see below. |
| `platforms.{id}.enabled` | `true` | `false` switches a platform off for the commands and the tools. |
| `platforms.{id}.base_url` | the platform's API | Point a platform at another API base URL, such as a self-hosted GitLab. It must be `https`, except for a server on this machine; otherwise the platform is switched off and the log says so. |

`{id}` is `github`, `gitlab`, `modrinth`, `hangar` or `spigotmc`.

## Tokens

Every token is optional: public projects are read without one. A token raises the
platform's rate limit and reaches private projects.

MCLibs keeps the tokens once for all plugins, encrypted in its database. Set one for a whole platform, or for one
project only, which then wins. MCLibs asks for the token after the command, so never type it in the command itself:

```
/mclibs token set github global
/mclibs token set github MCEngine/repoA
/mclibs token set modrinth AANobbMI
```

Name a project as you name it to MCPackage. A token counts at once. `/mclibs token list` shows what is set, and
`/mclibs token remove` removes one.

| Platform | Token | Sent as |
|---|---|---|
| GitHub | A personal access token; read-only contents is enough. | `Authorization: Bearer …` |
| GitLab | A personal access token with `read_api`. Needed for GitLab's global search; without it, search uses the public project listing. | `PRIVATE-TOKEN` |
| Modrinth | A personal access token. | `Authorization` |
| Hangar | An API key. MCPackage exchanges it for a short-lived token and renews it. | `Authorization: HangarAuth …` |
| SpigotMC | None; the API takes no token. | — |

A token is sent to its own platform only. It is never logged, shown in chat or handed to an AI.

## The agent's key and models

```yaml
agents:
  token: global
  text: global
  image: global
  video: global
  speech: global
  decisions: global
  embeddings: global
  rerank: global
  transcription: global
  audio: global
```

`token` is the API key; the other nine keys name the model for each modality.
MCPackage uses only `text` and `token`: when a release ships more than one jar,
`/package install` and `/package update` ask that model which one runs on this server (see
[Commands](commands.md#how-a-run-behaves)). `/package update` also has MCAgents read the files you wrote in your own words with it. The request goes to MCAgents'
`openrouter.url` when MCAgents is installed, otherwise to `https://openrouter.ai/api/v1`.
With no key or model resolved, the commands take the first jar and say so. The AI tools
run on the caller's agent and never use this block; the other modalities are kept so
every plugin has the same settings for it.

`global` means "whatever MCAgents is configured with": MCPackage asks the running
MCAgents for the same key on every request. Any other value is used as
written — a model such as `openrouter/free`, or `{provider}:{model}` for another provider of MCAgents, or an API key.
Model ids are lower-cased.

## Which versions this server runs

Servers can share one database and still run different versions of a plugin. So what a server runs is in texts of that
server, in `plugins/MCLibs/local.db`, and the database holds only the newest version of each plugin.

There is one text file per plugin, such as `installed/MCEconomy.md`. `/mclibs files list MCPackage` shows their names and
`/mclibs files read MCPackage installed/MCEconomy.md` shows one:

```
# MCEconomy

- Version: 3.6.0
- Platform: github
- Project: MCClauneck/mceconomy
- Jar: MCEconomy.jar
```

A file gets there in one of these ways:

* **You tell the AI.** Write your versions, in any words, in `/package chat` or `/package ask`, such as "we run MCEconomy 3.6.0 and
  LuckPerms 5.5.0". The AI saves one file per plugin. When nobody knows yet where a plugin comes from, the AI looks for it
  or asks you.
* **MCPackage does it** after every install, and after every update that worked.

`/package update` reads these files, asks each platform for the newest version, saves that in the database and compares
the two. A file in other words than the lines above is read by the AI first, and MCPackage then writes the lines into it. The AI only
counts when the file really says it, so it can never make up a version or a project. A plugin
whose version or project is still missing is not updated, and the report names it.

When a platform does not answer, the report says when another server already found a newer version. When the jar in
`plugins/` has another version than the file, the jar is right and the file is corrected.

`/package uninstall` removes the file together with the jar. `/mclibs files delete` only stops MCPackage tracking that
plugin.

## Folders

MCPackage has no folder of its own. A jar has to be a real file, so jars that wait are in the folder of MCLibs:

| Folder | Holds |
|---|---|
| `plugins/MCLibs/mcpackage/downloads/` | Installs waiting to be moved into `plugins/`; a jar is left here when its name is already taken. |
| `plugins/MCLibs/mcpackage/uninstall/` | One marker per jar `/package uninstall` removed from the records, named after the jar. MCPackage deletes `plugins/{name}` and the marker when the server stops and when it next loads; a locked jar keeps its marker for the next pass. |
| `plugins/MCLibs/mcpackage/update/` | Where `/package update` stages newer jars. MCPackage moves them into `plugins/` itself — see [Commands](commands.md#how-a-run-behaves). |
