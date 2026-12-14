---
name: add-package-platform
description: Steps for adding a new plugin source next to GitHub, GitLab, Modrinth, Hangar and SpigotMC, from provider to AI tools.
metadata:
  tags: agents/skill area/providers
  related: "package-platforms module-boundaries"
  updated: "2026-12-14"
---

# Add a Package Platform

Adds a plugin source next to GitHub, GitLab, Modrinth, Hangar and SpigotMC, from provider to AI tools.

## When to Use

- A new plugin source must be searchable and downloadable.

## Steps

1. **Add the platform type.** Add a constant to `api/model/PlatformType` with its id, display
   name, default API base URL and state file name. `fromId`, `Arguments`, `SearchReport`,
   `PackageStateStore`, `CentralPackageStates` and `PackageConfig` read `values()`, so they
   follow without edits.
2. **Write the provider.** Create `common/provider/{Name}Provider` extending
   `AbstractHttpProvider`. Implement the remaining `IPlatformProvider` methods and
   `fetchFile`, override `authenticate` when the platform takes a token header, and raise
   `ProviderException` with a `Reason` on failure. The base class owns file choice and
   writing the jar.
   Module limits: [[module-boundaries|Module Boundaries]].
3. **Register the provider.** Add a `case` for the new constant to the switch in
   `ProviderRegistry.create`; the switch is exhaustive, so the build fails until it is there.
4. **Configure it.** Add a `platforms.{id}` block (`enabled`, `base_url`, `token`) to all four
   `platforms/*/src/main/resources/config.yml` copies, which are identical.
5. **Add the tools.** Create `tools/{id}/` with `{Prefix}DiscoveryTool`, `CheckVersionTool`,
   `DependencyTool`, `DownloadTool` and `RecordTool`, each extending the matching
   `Abstract*Tool` and passing the platform and its project hint, plus a `package-info.java`.
   Add all five to `PackageTools.all`.
6. **Test.** Add the provider's cases to `common` `ProviderTest` against a fake
   `HttpTransport` (`FakeTransport`), and raise the tool count in `PackageToolsTest`.
7. **Document it.** Add the platform to `wiki/platforms.md`, its tokens to
   `wiki/configuration.md`, the new tool count and names to `wiki/ai-tools.md`, the
   `{platform}` list in `wiki/commands.md`, the platform lists and tool counts in
   `PackageTools`, in the `commands.mcpackage` description and `softdepend` comment of the four
   `plugin.yml` files, and in `README.md`.

## Verification

```bash
./gradlew :common:test
```

`ProviderTest` covers the provider and `PackageToolsTest` the tool count.

## Related

- [Add a Tool Operation](../add-tool-operation/SKILL.md)
