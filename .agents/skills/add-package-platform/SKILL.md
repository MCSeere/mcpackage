---
name: add-package-platform
description: Steps for adding a new plugin source next to GitHub, GitLab, Modrinth, Hangar and SpigotMC, from provider to AI tools.
metadata:
  tags: agents/skill area/providers
  related: "package-platforms module-boundaries"
  updated: "2026-12-24"
---

# Add a Package Platform

Adds a plugin source next to GitHub, GitLab, Modrinth, Hangar and SpigotMC, from provider to AI tools.

## When to Use

- A new plugin source must be searchable and downloadable.

## Steps

1. **Add the platform type.** Add a constant to `api/src/main/java/io/github/mcseere/mcpackage/api/model/PlatformType.java` with its id, display
   name, default API base URL and state file name. `fromId`, `Arguments`, `SearchReport`,
   `PackageStateStore`, `CentralPackageStates` and `PackageConfig` read `values()`, so they
   follow without edits.
2. **Write the provider.** Create `common/src/main/java/io/github/mcseere/mcpackage/common/provider/{Name}Provider.java` extending
   `AbstractHttpProvider`. Implement the remaining `IPlatformProvider` methods and
   `fetchFile`, override `authenticate` when the platform takes a token header, and raise
   `ProviderException` with a `Reason` on failure. The base class owns file choice and
   writing the jar. `common` is pure Java: no Bukkit, Paper, Folia or MCAgents type. HTTP, JSON
   and version comparison come from MCLibs (`compileOnly`), never shaded or copied. A token goes
   only to addresses under the platform's `base_url`. `MCPackageProvider` needs no change.
3. **Register the provider.** Add a `case` for the new constant to the switch in
   `ProviderRegistry.create`; the switch is exhaustive, so the build fails until it is there.
4. **Configure it.** Add a `platforms.{id}` block (`enabled`, `base_url`, `token`) to
   `platforms/engine/src/main/resources/config.yml`.
5. **Add the tools.** Add a `Hints` row to `PackageTools.PLATFORMS`: how the platform
   addresses a project, what a search query means and where dependencies come from. The five
   tools follow from it.
6. **Test.** Add the provider's cases to `common` `ProviderTest` against a fake
   MCLibs `HttpTransport` (`FakeTransport`), raise the tool count in `PackageToolsTest`, and
   add the new tools to `tools/src/test/resources/tool-contract.txt`.
7. **Document it.** Add the platform to `wiki/platforms.md`, its tokens to
   `wiki/configuration.md`, the new tool count and names to `wiki/ai-tools.md`, the
   `{platform}` list in `wiki/commands.md`, the platform lists and tool counts in
   `PackageTools`, in the `commands.mcpackage` description and `softdepend` comment of
   `plugin.yml`, and in `README.md`.

## Verification

```bash
./gradlew build
```

`ProviderTest` covers the provider and `PackageToolsTest` the tool count. The build needs
`GITHUB_ACTOR` and `GITHUB_TOKEN` set, for the MCLibs libraries on GitHub Packages.

## Related

- [Add a Tool Operation](../add-tool-operation/SKILL.md)
