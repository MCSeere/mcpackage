---
name: add-config-key
description: Steps for adding a new setting to MCPackage and reading it into PackageConfig.
metadata:
  tags: agents/skill area/config
  related: "repository-map"
  updated: "2026-12-26"
---

# Add a Config Key

Adds a setting and reads it into `PackageConfig`.

## When to Use

- A new setting must be configurable by the server owner.

## Steps

1. **Write the key.** Add it with a comment to
   `bukkit/src/main/java/io/github/mcseere/mcpackage/bukkit/DefaultSettings.java`.
2. **Read it.** Add a component to the `PackageConfig` record in `bukkit/src/main/java/io/github/mcseere/mcpackage/bukkit/config/PackageConfig.java` and read it in
   `PackageConfig.from` with a default and bounds, as `http.timeout_seconds` and
   `search.limit` are. The AI key and models are shared settings of
   MCLibs, read by `AgentsConfig`; add no agent key here.
3. **Use it.** `MCPackageRuntime.create` (in `bukkit/src/main/java/io/github/mcseere/mcpackage/bukkit/MCPackageRuntime.java`)
   builds the services from the config, so pass the value into the service that needs it. In
   `MCPackageLifecycle` read it as `this.runtime.config()`, inside a lambda when a handler needs it,
   as the search limit is. `/package reload` rebuilds the runtime, so the key needs no reload code
   of its own. A token is never logged or shown, and is sent only to its own platform.
4. **Document it.** Add the key to `wiki/configuration.md`.

## Verification

```bash
./gradlew build
```

Add a test under `bukkit/src/test/java` for a key with a fallback or a range. The build needs
`GITHUB_ACTOR` and `GITHUB_TOKEN` set, for the MCLibs libraries on GitHub Packages.

## Related

- [Add a Subcommand](../add-subcommand/SKILL.md)
