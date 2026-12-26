# Changelog: 0.22.0

**Released:** 2026-12-26

MCPackage has no folder of its own any more, and it uses the tokens that MCLibs keeps for all plugins. It needs MCLibs 0.13.0 or newer.

## Changed

- Tokens of GitHub, GitLab, Modrinth and Hangar come from `/mclibs token set <platform> <global|project>`. A token for one project wins over the global one, and it counts at once.
- The text files with the versions of this server are in the database of MCLibs on that server. `/mclibs files list MCPackage` shows them.
- Jars that wait for the next start are in `plugins/MCLibs/mcpackage/`.

## Removed

- The settings `platforms.{id}.token`. Set the tokens again with `/mclibs token set`.

## After the update

- Tell the AI in `/package chat` once more which versions this server runs. The old folder `plugins/MCPackage/` can go after the first start.
