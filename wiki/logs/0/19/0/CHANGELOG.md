# Changelog: 0.19.0

**Released:** 2026-12-25

Fixes from a security check of the plugin. A jar is checked before it reaches the server, and the AI installs nothing without your yes.

## Fixed

- The AI can no longer install or record a jar by itself. MCAgents asks the person first, so a text in chat cannot make it install something.
- A download is compared with the size and checksum of the platform (Modrinth, Hangar, GitHub). A jar that differs is refused. GitLab and SpigotMC publish no checksum, so the report says NOT VERIFIED.
- Jars come only from `https` addresses. A link inside a SpigotMC web page is no longer followed: the message names the page, and you download it by hand.
- An update never replaces the jar of another plugin, and uninstall also removes the old jar of an update that renamed it.
- A failed install takes its jar out again, and a new install is no longer deleted by an old uninstall.
- A jar that only adds a word to its version is no longer updated on every run.

## Changed

- The central server must have an `https` address, unless it runs on the same machine. An issued key (`mcc_...`) signs each request and is never sent.
- A platform with a `base_url` that is not `https` is switched off, and the log says so.

## Upgrading

Needs MCLibs 0.8.0 or newer. Update MCLibs first, then replace the jar and restart.
