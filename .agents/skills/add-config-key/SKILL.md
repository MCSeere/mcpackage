---
name: add-config-key
description: Steps for adding a new config.yml setting to MCPackage and reading it into PackageConfig.
metadata:
  tags: agents/skill area/config
  related: "repository-map"
  updated: "2026-12-24"
---

# Add a Config Key

Adds a `config.yml` setting and reads it into `PackageConfig`.

## When to Use

- A new setting must be configurable by the server owner.

## Steps

1. **Write the key.** Add it with a comment to
   `platforms/engine/src/main/resources/config.yml`.
2. **Read it.** Add a component to the `PackageConfig` record and read it in
   `PackageConfig.from` with a default and bounds, as `http.timeout_seconds` and
   `search.limit` are. The `agents` block is read by
   the MCLibs `AgentsConfig`, so a new agent key belongs there.
3. **Use it.** Read the value from `MCPackageRuntime.config()` (in `MCPackagePlugin`, `this.runtime.config()`). `/package reload` rebuilds the
   runtime through `reloadRuntime`, so the key needs no reload code of its own. A token is
   never logged or shown.
4. **Document it.** Add the key to `wiki/configuration.md`.

## Verification

```bash
./gradlew :bukkit:test
```

Add a test beside `PackageConfig` for a key with a fallback or a range.

## Related

- [Add a Subcommand](../add-subcommand/SKILL.md)
