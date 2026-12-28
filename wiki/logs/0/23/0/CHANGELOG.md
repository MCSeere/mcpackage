# Changelog: 0.23.0

**Released:** 2026-12-28

MCPackage keeps an event log and an audit log.

## Added

- `/mcpackage log events` shows what happened, and `/mcpackage log audit` who changed what, with filters for the player, the type, the severity, the time and the server. Both need `mcseere.mcpackage.log`, which operators have. Whoever has it can also ask the AI, with `/mcpackage ask`.
- Entries of MCPackage itself:
  - `updates.checked`: A check for updates ended: how many plugins were checked, updated, available, failed or not known.
  - `package.updated`: An update was staged or failed: the version before and after, and why it failed.
  - `package.installed`: A plugin was installed, skipped or failed: the platform, the project, the version and the file.
  - `package.uninstalled`: A plugin was removed, or why not.
  - `package.recorded`: A jar in the folder was recorded.
  - `version.saved`: A person or the AI told the version of a plugin.
- Every use of a command, every menu, every use of an AI tool, each changed setting, failed and slow database calls, warnings, the start and the stop are recorded too.

The log never holds chat, passwords, tokens, keys, addresses, coordinates or items.

## Upgrading

Stop the server, update MCLibs to 0.14.0 or newer, replace the jar and start the server. Permissions you set stay as they are. With `database.type: central` in MCLibs, the central server needs 1.8.0 or newer.
