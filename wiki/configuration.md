# Configuration

`plugins/MCPackage/config.yml` is read at startup and by `/package reload`.

| Key | Default | Meaning |
|---|---|---|
| `enable` | `true` | `false` keeps the plugin installed but switched off. |
| `http.timeout_seconds` | `30` | How long one platform request may take (at least 5). |
| `search.limit` | `5` | The most results per platform `/package search` shows (1 to 25). |
| `agent.write_logs` | `true` | Have MCAgents write each log entry, using the model and key under `agents`. |
| `agents.model` | `global` | The OpenRouter model the agent writes log entries with; see [The agent's model and key](#the-agents-model-and-key). |
| `agents.token` | `global` | The OpenRouter API key the agent spends; see below. |
| `platforms.{id}.enabled` | `true` | `false` switches a platform off for the commands and the tools. |
| `platforms.{id}.base_url` | the platform's API | Point a platform at another API base URL, such as a self-hosted GitLab. |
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

## The agent's model and key

```yaml
agents:
  model: global
  token: global
```

`global` means "whatever MCAgents is configured with": MCPackage reads `agents.model`
and `agents.token` from `plugins/MCAgents/config.yml` each time the agent writes an
entry, through MCAgents' `getAgentsModel()` and `getAgentsToken()` (MCAgents 6.2.0;
an older MCAgents answers with its default model and server key). Any other value is
used as written — an OpenRouter model id such as `openrouter/free`, or an OpenRouter API
key — so MCPackage can run on its own model or key while the rest of the server shares
MCAgents'. Model ids are lower-cased.

If neither this file nor MCAgents gives a model and a key, the entry is written from the
plain report with a note saying which one is missing.

## State files

`plugins/MCPackage/github.json`, `gitlab.json`, `modrinth.json`, `spigotmc.json` and
`papermc.json` (Hangar) record what MCPackage installed, and only that. A record is
written by `/package install`, by `/package update` when it stages a newer version, and
by the `mcpackage_{platform}_record` [AI tool](ai-tools.md) — never by the download tool.
Each project has at most one record; writing it again replaces it.

```json
{
  "packages": [
    {
      "projectId": "luckperms",
      "versionId": "AbC123",
      "version": "5.4.140",
      "fileName": "LuckPerms-Bukkit-5.4.140.jar",
      "installedAt": "2026-10-25T12:30:00Z"
    }
  ]
}
```

`/package update` checks every record. A file that cannot be read is reported and left
alone, never overwritten. Delete a record to stop MCPackage tracking that plugin.

## Other folders

| Folder | Holds |
|---|---|
| `plugins/MCPackage/logs/` | One Markdown log per day, `{yyyy-MM-dd}.md`. |
| `plugins/MCPackage/downloads/` | Installs waiting to be moved into `plugins/`; a jar is left here when its name is already taken. |
| `plugins/update/` | The server's update folder, where `/package update` stages newer jars. |
