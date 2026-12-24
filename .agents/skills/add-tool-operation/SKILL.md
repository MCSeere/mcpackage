---
name: add-tool-operation
description: Steps for adding a new kind of MCAgents tool that every package platform offers, such as a sixth operation next to download and record.
metadata:
  tags: agents/skill area/tools
  related: "permission-nodes module-boundaries"
  updated: "2026-12-24"
---

# Add a Tool Operation

Adds a kind of MCAgents tool that every package platform offers, such as a sixth operation next to download and record.

## When to Use

- Every platform needs a new tool operation.

## Steps

1. **Write the tool.** Create `tools/src/main/java/io/github/mcseere/mcpackage/tools/{Work}Tool.java` extending
   `PlatformTool`.
   Implement `operation()` (the tool name becomes `mcpackage_{platform}_{operation}`),
   `permission()`, `getDescription()`, `getParametersJsonSchema()` and `run`. Read arguments
   with `ToolArguments`; the base class checks the node through `ToolAccess`.
2. **Pick the node.** Reuse `Permissions.SEARCH` for read-only work or `Permissions.INSTALL`
   for work that changes the server. A new node is a constant in
   `api/src/main/java/io/github/mcseere/mcpackage/api/Permissions.java` built from `PREFIX`,
   declared in `platforms/engine/src/main/resources/plugin.yml` with `default: op` and the
   `mcseere.mcpackage.command` child, and listed under `mcseere.mcpackage.*`.
3. **Do the work through `packages()`.** It is `MCPackageProvider`. When it lacks the function,
   add one there: one delegation to a class in `common/service`, a Javadoc, and the matching
   `skills/` file in the same commit. Only what needs the live server (the caller's permission,
   installed plugin names) goes on `PackageToolPort`, implemented in
   `bukkit/src/main/java/io/github/mcseere/mcpackage/bukkit/tools/BukkitPackageToolPort.java`.
   Never import a Bukkit or MCAgents type in `tools`.
4. **Build it for every platform.** Add it to `PackageTools.all`. A text that differs between
   platforms becomes a component of `PackageTools.Hints`.
5. **Test.** Raise the tool count in `PackageToolsTest` and cover the new answer and its
   refusals there with the fake port, store and platform providers. Add the tools to
   `tools/src/test/resources/tool-contract.txt`.
6. **Document it.** Add the tool to the tables in `wiki/ai-tools.md`, update its tool count,
   and update the count in the `softdepend` comment of `plugin.yml`.

## Verification

```bash
./gradlew build
```

`PackageToolsTest` checks the tool count and `ToolContractTest` every name, node, description and schema. The build needs
`GITHUB_ACTOR` and `GITHUB_TOKEN` set, for the MCLibs libraries on GitHub Packages.

## Related

- [Add a Package Platform](../add-package-platform/SKILL.md)
