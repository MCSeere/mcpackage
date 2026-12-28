# Changelog: 0.22.1

**Released:** 2026-12-28

Players are told only about the commands they may use.

## Fixed

- The server no longer prints the operator commands of MCPackage to every player: the usage line of `/mcpackage` only points to `/mcpackage help`, which lists what the reader may use.

## Upgrading

Stop the server, replace the jar and start it. Permissions you set stay as they are. Update MCLibs to 0.13.1 too, which answers `help` for commands that have no help of their own.
