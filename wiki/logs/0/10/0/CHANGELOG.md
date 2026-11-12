# Changelog — 0.10.0

**Released:** 2026-11-12

A minor release. Every MCPackage AI tool names a permission node, so MCAgents 6.9.0 and
later only offer a player the tools they may use and no tokens go on the rest.

## Added

- `PluginTool#getPermission()`, answered to MCAgents through the tool adapter (#45).

## Changed

- `mcpackage_<platform>_discovery` is only offered to operators and holders of `mcseere.mcpackage.search` (#45).
- `mcpackage_<platform>_check_version` is only offered to operators and holders of `mcseere.mcpackage.search` (#45).
- `mcpackage_<platform>_dependency` is only offered to operators and holders of `mcseere.mcpackage.search` (#45).
- `mcpackage_<platform>_download` is only offered to operators and holders of `mcseere.mcpackage.install` (#45).
- `mcpackage_<platform>_record` is only offered to operators and holders of `mcseere.mcpackage.install` (#45).

## Upgrading

Drop in the new jar. Players keep the tools they have today; deny a node to hide one.
Older MCAgents versions ignore the nodes.
