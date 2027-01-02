# Changelog: 0.25.0

**Released:** 2027-01-02

You can list what MCPackage recorded, and the AI can list, update and uninstall it.

## Added

- `/package list` names the recorded plugins. Operators only (`mcseere.mcpackage.list`).
- AI tools `mcpackage_list_installed`, `mcpackage_uninstall`, `mcpackage_check_updates` and `mcpackage_update`. The AI asks before it uninstalls or updates.

## Upgrading

Stop the server, replace the jar and start it.
