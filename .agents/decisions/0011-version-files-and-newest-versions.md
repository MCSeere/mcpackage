---
name: 0011 Version Files and Newest Versions
description: What a server runs is in its own text files; the shared database holds only the newest version of each plugin.
tags:
  - agents/decision
date: 2026-12-26
status: accepted
---

# 0011 Version Files and Newest Versions

## Context

The owner wants the state out of JSON files. A shared record cannot describe two servers: when one updated, the other looked updated too. The owner also wants an operator to name the versions in `/package chat`, an agent to save and read them as plain text, one subject per file, and an update to write the file.

## Decision

- `VersionNotes` keeps one Markdown file per plugin in `installed/`, through `LocalData.files` of MCLibs, so it is in `local.db` of that server and not on the disk. `SaveVersionsTool` writes what a person names; an install and an update write it too.
- `LatestVersions` holds the newest version of each plugin with its platform and project, in the settings of MCPackage (`latest`), so it needs no table and follows the database of MCLibs.
- The agent reads text, the code compares versions. `AgentNoteReader` sends only notes that lack a version or a source, in one request, and its answer counts only when the note holds the value.
- The rule of one subject per file is in the file tool of MCLibs, for every plugin.
- The JSON files, `database.type`, the central store and the server id are gone. Nothing reads the old files.

## Consequences

- A server that updates to 0.21.0 knows no versions until a person names them once.
- A plugin that one server knows needs only its version on the next one.
