---
name: Add a Config Key
description: Steps for adding a new config.yml setting to MCPackage and reading it into PackageConfig.
tags:
  - agents/skill
  - area/config
related:
  - "[[repository-map]]"
updated: 2026-12-05
---

# Add a Config Key

Adds a `config.yml` setting and reads it into `PackageConfig`.

## When to Use

- A new setting must be configurable by the server owner.

## Steps

1. **Write the key.** Add it with a comment to all four
   `platforms/{engine,spigotmc,papermc,foliamc}/src/main/resources/config.yml`, which stay
   identical. The engine copy is the one the universal jar ships.
2. **Read it.** Add a component to the `PackageConfig` record and read it in
   `PackageConfig.from` with a default and bounds, as `http.timeout_seconds` and
   `search.limit` are. Agent keys belong in `AgentsSettings` instead, covered by
   `AgentsSettingsTest`.
3. **Use it.** Read the value from `MCPackageRuntime.config()`. `/package reload` rebuilds the
   runtime through `reloadRuntime`, so the key needs no reload code of its own. A token is
   never logged or shown.
4. **Document it.** Add the key to `wiki/configuration.md`.

## Verification

```bash
./gradlew :bukkit:test
```

`AgentsSettingsTest` covers agent keys; add a test beside `PackageConfig` for other keys.

## Related

- [[add-subcommand|Add a Subcommand]]
