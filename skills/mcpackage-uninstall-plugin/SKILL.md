---
name: mcpackage-uninstall-plugin
description: Lets another plugin uninstall a server plugin that MCPackage recorded, so it is gone from the next start. Use it when your plugin removes plugins for an administrator.
metadata:
  tags: agents/skill plugin/mcpackage
  updated: "2026-12-24"
---

# Uninstall a Plugin with MCPackage

This skill removes the record of a plugin now and its jar when the server stops.

## When to Use

- A plugin that MCPackage recorded must be removed.

Only recorded plugins can be uninstalled this way.

## Prerequisites

- Java 25, and a plugin for SpigotMC, PaperMC or Folia.
- The server runs MCPackage 0.14.0 or newer with MCLibs 0.4.0 or newer. MCPackage ships switched off: set
  `enable: true` in `plugins/MCPackage/config.yml`.
- `plugin.yml` of your plugin:

```yaml
softdepend: [MCPackage]
```

  Use `depend: [MCPackage]` when your plugin is useless without it.
- `build.gradle` of your plugin. The environment variables `GITHUB_ACTOR` and `GITHUB_TOKEN` hold a GitHub
  account and a token that can read packages.

```groovy
repositories {
    maven {
        url = 'https://maven.pkg.github.com/MCSeere/mcpackage'
        credentials {
            username = System.getenv('GITHUB_ACTOR')
            password = System.getenv('GITHUB_TOKEN')
        }
    }
}

dependencies {
    compileOnly 'io.github.mcseere:mcpackage-api:0.15.0'
    compileOnly 'io.github.mcseere:mcpackage-common:0.15.0'
}
```

- Never shade these libraries into your jar. The server already runs them.

## Steps

**MCPackage checks no permission here.** This changes what the server runs. When a player or an AI asks for it,
check that caller yourself before you call, on the thread that owns the player.

1. Add this class:

```java
package com.example.yourplugin;

import io.github.mcseere.mcpackage.api.model.PlatformType;
import io.github.mcseere.mcpackage.common.MCPackageProvider;

import org.bukkit.Bukkit;

import java.util.logging.Logger;

/** The only class of this plugin that uninstalls with MCPackage. */
public final class PluginRemover {

    /** Check the permission of the caller before. */
    public void uninstall(PlatformType platform, String projectId, Logger log) {
        MCPackageProvider mcpackage = mcpackage();
        if (mcpackage == null) {
            return;
        }
        mcpackage.uninstall(platform, projectId).thenAccept(report -> {
            log.info(report.summary());
            report.lines().forEach(log::info);
        });
    }

    /** The API of MCPackage, or null when it is missing or switched off. Looked up at every call. */
    private static MCPackageProvider mcpackage() {
        return Bukkit.getPluginManager().isPluginEnabled("MCPackage")
                ? Bukkit.getServicesManager().load(MCPackageProvider.class) : null;
    }
}
```

2. The function of `io.github.mcseere.mcpackage.common.MCPackageProvider`:

   `CompletableFuture<UninstallReport> uninstall(PlatformType platform, String projectId)`

   `projectId` is compared ignoring case. An update waiting for that jar is thrown away. Neither argument may be `null`.

3. `io.github.mcseere.mcpackage.common.service.UninstallReport(PlatformType platform, String projectId, boolean success, String message, List<String> notes)`,
   with `String summary()` and `List<String> lines()`. A project that is not recorded gives `success()` false. The future
   completes normally. `lines()` can name work left for the administrator.

4. `io.github.mcseere.mcpackage.api.model.PlatformType` is `GITHUB`, `GITLAB`, `MODRINTH`, `HANGAR` or `SPIGOTMC`.
`id()` gives `github`, `gitlab`, `modrinth`, `hangar`, `spigotmc`. `displayName()` gives the name to show.
`PlatformType.fromId(String)` returns `Optional<PlatformType>` for a typed id.

A project id is what the platform itself uses: `owner/repo` on GitHub, a numeric id or `group/project` on GitLab,
a slug or id on Modrinth, `author/slug` on Hangar, a numeric resource id on SpigotMC.

5. Every function may be called on any thread, including a game or region thread. A future completes on a
background thread, so do not touch a player or a world in the callback. Go back first. On PaperMC and Folia:
`player.getScheduler().run(plugin, task -> player.sendMessage(text), null);`. On SpigotMC:
`Bukkit.getScheduler().runTask(plugin, () -> player.sendMessage(text));`.

## Without MCPackage

`uninstall` returns without doing anything.

## Verification

1. Uninstall a recorded project on a test server. The report says the jar is deleted when the server stops.
2. Restart. The jar is gone.
3. Uninstall it again. `success()` is false.
