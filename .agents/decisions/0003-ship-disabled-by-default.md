---
name: 0003 Ship Disabled by Default
description: Every platform config.yml ships enable false so a fresh install does nothing until the owner configures it.
tags:
  - agents/decision
  - area/config
date: 2026-11-13
status: accepted
related:
  - "[[add-config-key]]"
  - "[[2026-11-13-disabled-default]]"
---

# 0003 Ship Disabled by Default

## Context

A fresh install must never start against a store nobody chose, such as the wrong `database.type` or central server.

## Decision

The engine, spigotmc, papermc and foliamc `config.yml` files ship `enable: false`.

## Consequences

- "Nothing happened" is a valid first run until an operator sets `enable: true`.
- The four `config.yml` copies stay identical ([[add-config-key]]).

## Evidence

- `platforms/engine/src/main/resources/config.yml`
- [[2026-11-13-disabled-default]]
