# Changelog: 0.21.0

**Released:** 2026-12-26

Each server knows its own plugin versions, and the shared database knows the newest ones.

## Added

- **Tell the AI your versions:** write "we run MCEconomy 3.6.0" in `/package chat` or `/package ask`. The AI saves one text file per plugin in `plugins/MCPackage/installed/`.
- The files need no fixed form. When you write one yourself, in any words, the AI reads it at the next `/package update`.
- For developers: `MCPackageProvider.saveVersions`, with a skill.

## Changed

- **One server never hides the old version of another.** The shared database holds only the newest version of each plugin. What a server runs is in its own files.
- `/package update` reads the files, saves the newest versions in the database, compares both, and updates the file after an update that worked.
- The AI cannot make up a version or a project: its answer counts only when the file says it.
- When one server knows where a plugin comes from, the next server needs only the version.
- The report names the plugins whose version or project is still missing.

## Removed

- The files `github.json`, `gitlab.json`, `modrinth.json`, `papermc.json`, `spigotmc.json` and `server-id.txt`, and the settings `database` and `central_server`.

## Upgrading

- MCLibs 0.12.0 or newer is needed.
- The old JSON files are not read. Tell the AI your versions once in `/package chat`.
