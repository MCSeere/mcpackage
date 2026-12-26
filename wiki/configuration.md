# Configuration

MCPackage has no `config.yml`. MCLibs keeps the settings of every plugin in one database, and all servers that
share this database have the same settings. Without any setup, MCPackage runs on the defaults below.

There are two ways to change a setting:

* **Ask the AI:** `/mcpackage chat` or `/mcpackage ask <text>`, such as "show 10 search results". This needs MCAgents and
  MCAgentsChat, and the node `mcseere.mcpackage.settings`, which operators have. The AI never gets a password, token or key:
  you type it in the chat when you are asked, and it goes straight into the database, encrypted.
* **By hand:** write only the keys you want to change into a new `plugins/MCPackage/config.yml` and restart. The plugin
  moves them into the database and renames the file to `config.yml.moved`. An old `config.yml` moves the same way.

A change counts after `/mcpackage reload` or a restart. [Settings of every plugin](https://github.com/MCEngine/mclibs/blob/master/wiki/guides/settings.md)
explains how servers share settings, the key file, and settings of one server only.

When MCLibs uses a shared database that MCPackage supports, MCPackage keeps its data there too. Set `database.type` only when MCPackage should use
another one.

| Key | Default | Meaning |
|---|---|---|
| `http.timeout_seconds` | `30` | How long one platform request may take (at least 5). |
| `search.limit` | `5` | The most results per platform `/package search` shows (1 to 25). |
| `agents.{modality}` | `global` | The model for `text`, `image`, `video`, `speech`, `decisions`, `embeddings`, `rerank`, `transcription` and `audio`; see [The agent's key and models](#the-agents-key-and-models). |
| `agents.token` | `global` | The API key the agent spends; see below. |
| `platforms.{id}.enabled` | `true` | `false` switches a platform off for the commands and the tools. |
| `platforms.{id}.base_url` | the platform's API | Point a platform at another API base URL, such as a self-hosted GitLab. It must be `https`, except for a server on this machine; otherwise the platform is switched off and the log says so. |
| `platforms.{id}.token` | `""` | The platform's token; see below. |

`{id}` is `github`, `gitlab`, `modrinth`, `hangar` or `spigotmc`.

## Tokens

Every token is optional: public projects are read without one. A token raises the
platform's rate limit and reaches private projects.

| Platform | Token | Sent as |
|---|---|---|
| GitHub | A personal access token; read-only contents is enough. | `Authorization: Bearer …` |
| GitLab | A personal access token with `read_api`. Needed for GitLab's global search; without it, search uses the public project listing. | `PRIVATE-TOKEN` |
| Modrinth | A personal access token. | `Authorization` |
| Hangar | An API key. MCPackage exchanges it for a short-lived token and renews it. | `Authorization: HangarAuth …` |
| SpigotMC | None; the API takes no token. | — |

A token is sent to its own platform only. It is never logged, shown in chat, written to a
state file, or handed to an AI.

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
[Commands](commands.md#how-a-run-behaves)). The request goes to MCAgents'
`openrouter.url` when MCAgents is installed, otherwise to `https://openrouter.ai/api/v1`.
With no key or model resolved, the commands take the first jar and say so. The AI tools
run on the caller's agent and never use this block; the other modalities are kept so
every plugin has the same settings for it.

`global` means "whatever MCAgents is configured with": MCPackage asks the running
MCAgents for the same key on every request. Any other value is used as
written — a model such as `openrouter/free`, or `{provider}:{model}` for another provider of MCAgents, or an API key.
Model ids are lower-cased.

## State files

`plugins/MCPackage/github.json`, `gitlab.json`, `modrinth.json`, `spigotmc.json` and
`papermc.json` (Hangar) record what MCPackage installed, and only that. A record is
written by `/package install`, by `/package update` when it stages a newer version, and
by the `mcpackage_{platform}_record` [AI tool](ai-tools.md) — never by the download tool.
Each project has at most one record; writing it again replaces it. Since 0.8.0 the jar
name has no version in it, so `version` here is the only place the installed version is
kept.

```json
{
  "packages": [
    {
      "projectId": "luckperms",
      "versionId": "AbC123",
      "version": "5.4.140",
      "fileName": "LuckPerms.jar",
      "installedAt": "2026-10-25T12:30:00Z"
    }
  ]
}
```

`/package update` checks every record. A file that cannot be read is reported and left
alone, never overwritten. `/package uninstall` removes a record together with its jar;
deleting a record by hand only stops MCPackage tracking that plugin.

### On the central server (`database.type: central`)

```yaml
database:
  type: "central"        # file (default) or central

central_server:
  url: "https://central.example.com"
  token: ""              # an issued key (mcc_...), or MCCENTRAL_SERVER_API_KEY
  timeout_seconds: 120
```

Use a key the central server issued, one for each game server, with the scope `mcpackage`.
It signs each request and is never sent. The master key works too, but it opens everything.
The address must be `https`, except for a server on this machine. With any other address, or
none, the log says so and the records are kept in files.

With `central`, the records live on the central server
([`MCEngine/server-axum`](https://github.com/MCEngine/server-axum), 1.0.0 or
newer) under `/api/mcpackage/servers/{server id}/packages` instead of the files above, so
the network has one place listing what each server runs. The server id is generated once
and kept in `plugins/MCPackage/server-id.txt`; copy that file to make two servers share one
record set. The client lives in `io.github.mcseere.mcpackage.common.central`, and like the
files it sends only the record, never a platform token. A request that fails is reported in
the command's answer.

## Other folders

| Folder | Holds |
|---|---|
| `plugins/MCPackage/downloads/` | Installs waiting to be moved into `plugins/`; a jar is left here when its name is already taken. |
| `plugins/MCPackage/uninstall/` | One marker per jar `/package uninstall` removed from the records, named after the jar (since 0.9.0). MCPackage deletes `plugins/{name}` and the marker when the server stops and when it next loads; a locked jar keeps its marker for the next pass. |
| `plugins/MCPackage/update/` | Where `/package update` stages newer jars (since 0.8.0; before, the server's `plugins/update/`). MCPackage moves them into `plugins/` itself — see [Commands](commands.md#how-a-run-behaves). |
