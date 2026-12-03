---
name: Add a Subcommand
description: Steps for adding a new /mcpackage subcommand with its own permission node, registration and documentation.
---

# Add a Subcommand

## Steps

1. **Name the node.** Add a constant to `api/Permissions`, built from `PREFIX`. Node rules:
   [Permission Nodes](../../rules/permission-nodes.md).
2. **Declare the node.** In all four `platforms/{engine,spigotmc,papermc,foliamc}/src/main/resources/plugin.yml`,
   add the node under `permissions` with a description, `default: op` and the
   `mcseere.mcpackage.command` child, list it under `mcseere.mcpackage.*`, and add the name to
   the `usage` line of `commands.mcpackage`. `PermissionDeclarationsTest` fails if any file
   misses it.
3. **Write the handler.** Create `bukkit/command/sub/Handle{Name}` implementing `Subcommand`:
   `name()`, `permission()` returning the new constant, `usage()`, `description()`, `run`
   and, when it takes arguments, `complete`. `PackageCommand` checks the node before `run`,
   so the handler does not check it again. Reuse `Arguments` for platform arguments.
4. **Keep the thread free.** Work that calls a platform or the disk goes through
   `MCPackageRuntime` services and answers when the future completes, as `HandleSearch`
   does.
5. **Register it.** Add it to the `subcommands` list in `AbstractMCPackagePlugin`, after
   `HandleHelp`, which must stay first. Help and tab completion pick it up from there.
6. **Document it.** Add rows to both tables in `wiki/commands.md`.
