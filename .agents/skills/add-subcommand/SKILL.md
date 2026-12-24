---
name: add-subcommand
description: Steps for adding a new /mcpackage subcommand with its own permission node, registration and documentation.
metadata:
  tags: agents/skill area/commands
  related: "permission-nodes"
  updated: "2026-12-24"
---

# Add a Subcommand

Adds a `/mcpackage` subcommand that is gated by its own permission node and listed in help and tab completion.

## When to Use

- A new `/mcpackage` (alias `/package`) subcommand is needed.

## Steps

1. **Name the node.** Add a constant to
   `api/src/main/java/io/github/mcseere/mcpackage/api/Permissions.java`, built from `PREFIX`
   (`mcseere.mcpackage.`). Every subcommand has its own node, and every node defaults to `op`,
   because the plugin changes what the server runs.
2. **Declare the node.** In `platforms/engine/src/main/resources/plugin.yml`,
   add the node under `permissions` with a description, `default: op` and the
   `mcseere.mcpackage.command` child, list it under `mcseere.mcpackage.*`, and add the name to
   the `usage` line of `commands.mcpackage`. `PermissionDeclarationsTest` fails if the file
   misses it.
3. **Write the handler.** Create `bukkit/src/main/java/io/github/mcseere/mcpackage/bukkit/command/sub/Handle{Name}.java` implementing `Subcommand`:
   `name()`, `permission()` returning the new constant, `usage()`, `description()`, `run`
   and, when it takes arguments, `complete`. `PackageCommand` checks the node before `run`,
   so the handler does not check it again. Reuse `Arguments` for platform arguments.
4. **Keep the thread free.** Work goes through `MCPackageProvider` (in
   `common/src/main/java/io/github/mcseere/mcpackage/common/`), which the handler takes in its
   constructor with `RunReporter`. Its functions return futures that complete off the game
   thread; send the result with `reporter.deliver(sender, report)`, or `reporter.send`, as
   `HandleSearch` does. When the provider lacks the function, add it: one delegation to a class
   in `common/service`, a Javadoc, and the matching `skills/` file in the same commit.
5. **Register it.** Add it to the `subcommands` list in `MCPackageLifecycle`, after
   `HandleHelp`, which must stay first. Help and tab completion pick it up from there.
6. **Document it.** Add rows to both tables in `wiki/commands.md`.

## Verification

```bash
./gradlew build
```

`PermissionDeclarationsTest` passes only when `plugin.yml` declares the node. The build needs
`GITHUB_ACTOR` and `GITHUB_TOKEN` set, for the MCLibs libraries on GitHub Packages.

## Related

- [Add a Config Key](../add-config-key/SKILL.md)
