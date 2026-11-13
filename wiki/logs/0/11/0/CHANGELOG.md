# Changelog — 0.11.0

**Released:** 2026-11-13

A minor release. MCPackage installs and updates only stable builds from Modrinth.

## Changed

- The latest Modrinth version is the newest one of type `release`. `/package install`,
  `/package update`, update checks and the AI check-version and download tools never take
  a beta or alpha as the latest any more (#48).
- A Modrinth project with only beta or alpha versions is refused with its newest one named;
  ask for that version by name to install it (#48).

## Upgrading

Drop in the new jar. Nothing to configure. To install a beta or alpha on purpose, name its
version in `/package install modrinth <project> <version>`.
