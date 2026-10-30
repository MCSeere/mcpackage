# Changelog — 0.6.0

**Released:** 2026-10-30

`/mcpackage` is hidden from anyone holding no MCPackage node, and the largest classes are
split so each file has one job. Behaviour, config keys and the `api` contract are unchanged.

## Added

- `mcseere.mcpackage.command` (default `op`), declared as the command's `permission:` in every
  `plugin.yml` and granted as a child by every subcommand node and by `mcseere.mcpackage.*`,
  so existing grants keep working (#23).
- `Permissions.COMMAND` in `api` (#23).
- A test proving every checked node is declared, with a description and an `op` default, in
  all four `plugin.yml` files (#23).

## Changed

- `Json` is split into `JsonReader` and `JsonWriter`; `AbstractHttpProvider` into
  `ProviderRequests`, `ProviderCalls` and `VersionFiles`; `SpigotMCProvider`'s download-page
  scraping into `SpigotMCDownloads`; `PluginDescriptorParser` into `YamlLines` and
  `PaperServerDependencies`; `MCAgentsToolAdapter` into `ToolInvocationHandler` and
  `AccountReader`; `InstallService` into `InstallTarget` and `PluginsFolder` (#24).
- `wiki/commands.md` lists every node with its default and why (#23).
