# Changelog — 0.7.0

**Released:** 2026-11-08

A minor release. `/package install` and `/package update` let the configured AI model
choose which jar to download when a release ships more than one, such as separate Folia,
Paper and Spigot builds, and they spend as few requests and tokens as they can doing it.

## Added

- `common.ai`: `OpenRouterFileSelector` sends every package of a run to the
  `agents.text` model in one chat completions request through the plugin's own
  `HttpTransport`, with the server type and Minecraft version, and reads the answer with
  `Json`/`JsonNode`; a file the package did not list is ignored (#30).
- `PlatformSupport#serverType()` names the server (`Folia`, `Paper`, `Spigot`), and the
  endpoint follows MCAgents' `openrouter.url` (#30).

## Changed

- `/package install` reads the state record first: an installed project is reported as
  skipped, not failed, before any platform request or AI call. A release with several
  jars is chosen by the AI (#31).
- `/package update` checks every record first and sends only the outdated packages with
  several jars to the AI, in one request, with the file each runs as now.
  `/package update check` makes no AI call (#32).
- A release with a single jar never reaches the AI. Without a key or model, or when the
  AI answers nothing usable, the first jar is taken as before and the report says why
  (#31, #32).

## Upgrading

Drop in the new jar. No config change: `agents.text` and `agents.token` (default
`global`, MCAgents' own) are what the commands now use. Without MCAgents or a key, the
commands behave as in 0.6.1.
