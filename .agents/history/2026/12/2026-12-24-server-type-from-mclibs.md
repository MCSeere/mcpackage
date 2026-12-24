---
name: Server Type From MCLibs
description: MCPackage no longer detects Spigot, Paper and Folia itself.
tags:
  - agents/history
date: 2026-12-24
---

# Server Type From MCLibs

- `ServerType` and its test are deleted. `MCPackageRuntime` reads `ServerType` of MCLibs 0.6.0, which a server now needs.
- The AI still gets the server type, because a release of another author can have one jar for each server. With one jar the AI is not asked.
