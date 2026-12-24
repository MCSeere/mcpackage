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

1. **Name the node.** Add a constant to `api/Permissions`, built from `PREFIX`. Node rules:
   [[permission-nodes|Permission Nodes]].
2. **Declare the node.** In `platforms/engine/src/main/resources/plugin.yml`,
   add the node under `permissions` with a description, `default: op` and the
   `mcseere.mcpackage.command` child, list it under `mcseere.mcpackage.*`, and add the name to
   the `usage` line of `commands.mcpackage`. `PermissionDeclarationsTest` fails if the file
   misses it.
3. **Write the handler.** Create `bukkit/command/sub/Handle{Name}` implementing `Subcommand`:
   `name()`, `permission()` returning the new constant, `usage()`, `description()`, `run`
   and, when it takes arguments, `complete`. `PackageCommand` checks the node before `run`,
   so the handler does not check it again. Reuse `Arguments` for platform arguments.
4. **Keep the thread free.** Work that calls a platform or the disk goes through
   `MCPackageProvider` (the handler takes it in its constructor, with `RunReporter`) and answers when the future completes, as `HandleSearch`
   does.
5. **Register it.** Add it to the `subcommands` list in `MCPackagePlugin`, after
   `HandleHelp`, which must stay first. Help and tab completion pick it up from there.
6. **Document it.** Add rows to both tables in `wiki/commands.md`.

## Verification

```bash
./gradlew :bukkit:test
```

`PermissionDeclarationsTest` passes only when `plugin.yml` declares the node.

## Related

- [Add a Config Key](../add-config-key/SKILL.md)
