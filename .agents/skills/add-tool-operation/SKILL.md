---
name: add-tool-operation
description: Steps for adding a new kind of MCAgents tool that every package platform offers, such as a sixth operation next to download and record.
metadata:
  tags: agents/skill area/tools
  related: "permission-nodes module-boundaries"
  updated: "2026-12-14"
---

# Add a Tool Operation

Adds a kind of MCAgents tool that every package platform offers, such as a sixth operation next to download and record.

## When to Use

- Every platform needs a new tool operation.

## Steps

1. **Write the base.** Create `tools/Abstract{Work}Tool` extending `AbstractPlatformTool`.
   Implement `operation()` (the tool name becomes `mcpackage_{platform}_{operation}`),
   `permission()`, `getDescription()`, `getParametersJsonSchema()` and `run`. Read arguments
   with `ToolArguments`; the base class checks the node through `ToolAccess`.
2. **Pick the node.** Reuse `Permissions.SEARCH` for read-only work or `Permissions.INSTALL`
   for work that changes the server. A new node follows step 1 and 2 of
   [Add a Subcommand](../add-subcommand/SKILL.md). Node rules:
   [[permission-nodes|Permission Nodes]].
3. **Reach the server through the port.** When the work needs something the server holds,
   add a method to `PackageToolPort` and implement it in `bukkit/tools/BukkitPackageToolPort`.
   Never import a Bukkit type in `tools`
   ([[module-boundaries|Module Boundaries]]).
4. **Add one tool per platform.** Create `{Prefix}{Work}Tool` in each of `tools/github`,
   `gitlab`, `modrinth`, `hangar` and `spigotmc`, passing the platform and its project hint
   like the existing tools, and add them to `PackageTools.all`.
5. **Test.** Raise the tool count in `PackageToolsTest` and cover the new answer and its
   refusals there with the fake port and provider.
6. **Document it.** Add the tool to the tables in `wiki/ai-tools.md`, update its tool count,
   and update the count in the `softdepend` comment of the four `plugin.yml` files.

## Verification

```bash
./gradlew :tools:test
```

`PackageToolsTest` checks the tool count and `ToolPermissionTest` the permission nodes.

## Related

- [Add a Package Platform](../add-package-platform/SKILL.md)
