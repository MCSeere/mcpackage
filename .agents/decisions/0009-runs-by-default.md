---
name: 0009 Runs by Default
description: config.yml has no enable key; the plugin starts when it is installed.
tags:
  - agents/decision
date: 2026-12-24
status: accepted
related:
  - "[[0003-ship-disabled-by-default]]"
  - "[[2026-12-24-run-by-default]]"
---

# 0009 Runs by Default

## Context

[[0003-ship-disabled-by-default]] shipped the plugin switched off until the owner of the server set `enable: true`. The owner of the project wants every plugin to run right after it is installed.

## Decision

- There is no `enable` key and no check for one. A key left in an old `config.yml` is ignored.
- The install records are kept in a file by default, so the first start needs no setup. No package is downloaded until someone asks for it.

## Consequences

- A server that kept the jar with `enable: false` runs the plugin after the update. Remove the jar to keep it off.
