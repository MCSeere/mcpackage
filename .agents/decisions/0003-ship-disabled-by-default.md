---
name: 0003 Ship Disabled by Default
description: The shipped config.yml has enable false so a fresh install does nothing until the owner configures it.
tags:
  - agents/decision
  - area/config
date: 2026-11-13
status: superseded
superseded-by: "[[0009-runs-by-default]]"
related:
  - "[Add a Config Key](../skills/add-config-key/SKILL.md)"
  - "[[2026-11-13-disabled-default]]"
---

# 0003 Ship Disabled by Default

## Context

A fresh install must never start against a store nobody chose, such as the wrong `database.type` or central server.

## Decision

The shipped `config.yml` has `enable: false`.

## Consequences

- "Nothing happened" is a valid first run until an operator sets `enable: true`.

## Evidence

- `platforms/engine/src/main/resources/config.yml`
- [[2026-11-13-disabled-default]]
