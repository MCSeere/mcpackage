---
name: Server Jar in bukkit
description: platforms/engine deleted, and bukkit builds the server jar.
tags:
  - agents/history
date: 2026-12-24
---

# Server Jar in bukkit

- `platforms/engine` is deleted. Its resources and tests are in `bukkit`, which builds the server jar. See [[0008-server-jar-in-bukkit]].
- `io.github.mcengine.build-logic` 0.4.1 to 0.5.0. The server jar is `build/libs/{Plugin}-{version}.jar`.
- `ServerType` takes the class loader it searches, so `ServerTypeTest` covers Paper with a stand-in class and `PaperServerTypeTest` is gone.
- Checked: `./gradlew build` passes, and only `ServerType` differs between the old and the new server jar.
