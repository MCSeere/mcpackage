---
name: Security Audit
description: Downloads are checked and contained, the AI asks before it installs, and central requests are signed.
tags:
  - agents/history
date: 2026-12-25
---

# Security Audit

- The download and record tools of the AI ran without a person, so text in chat could make an operator's AI install a jar. Both now need a confirmation.
- A jar was installed without a check. Size and checksum are now compared (Modrinth SHA-512, Hangar SHA-256, GitHub digest), and a jar without a checksum is reported as `NOT VERIFIED`. See [[package-platforms]].
- A jar could come over plain http, or from the first link of an outside page behind SpigotMC. Only https is used now, and no link in a page is followed. A platform `base_url` that is not https switches the platform off.
- A zip bomb was unpacked to find `plugin.yml`. The zip directory is read instead. MCLibs 0.8.0 limits an answer to 256 MB.
- The central server got the master key as a bearer token, also over http. MCLibs 0.8.0 signs with an issued key and refuses http, and MCPackage then keeps the records in files. `central_server.url` is empty by default.
- `/mcpackage update` skips a record whose jar is not on the server, refuses a jar of another plugin, and no longer repeats for a jar that only adds a word to its version.
- `/mcpackage uninstall` also removes the old jar of an update that renamed it.
- A failed record takes the jar out of `plugins/` again, and an install removes an old uninstall marker of that name.
- The Gradle wrapper checks its download, and `publish.yml` hands no secrets to the shared workflow.
- Checked: `./gradlew build` passes.
- The MCLibs libraries are named `mclibs-*` from 0.8.0 on, because the owner renames the repository to `mclibs`.
