---
name: mcpackage-update-plugins
description: Lets another plugin check every plugin MCPackage recorded for a newer version, or download the updates to apply on the next restart. Use it for a scheduled or button driven update.
metadata:
  tags: agents/skill plugin/mcpackage
  updated: "2026-12-24"
---

# Update Plugins with MCPackage

This skill checks or updates all recorded plugins at once.

## When to Use

- You want to know which recorded plugins are outdated, or to stage their updates.

Not for a plugin MCPackage has no record of.

## Prerequisites

- Java 25, and a plugin for SpigotMC, PaperMC or Folia.
- The server runs MCPackage 0.17.0 or newer with MCLibs 0.6.0 or newer. MCPackage ships switched off: set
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
    compileOnly 'io.github.mcseere:mcpackage-api:0.17.0'
    compileOnly 'io.github.mcseere:mcpackage-common:0.17.0'
}
```

- Never shade these libraries into your jar. The server already runs them.

## Steps

**MCPackage checks no permission here.** `update(true)` changes what the server runs. When a player or an AI asks
for it, check that caller yourself before you call, on the thread that owns the player.

1. Add this class:

```java
package com.example.yourplugin;

import io.github.mcseere.mcpackage.common.MCPackageProvider;
import io.github.mcseere.mcpackage.common.service.UpdateReport;

import org.bukkit.Bukkit;

import java.util.logging.Logger;

/** The only class of this plugin that updates with MCPackage. */
public final class PluginUpdates {

    /** @param apply true to download the updates, false to only check */
    public void run(boolean apply, Logger log) {
        MCPackageProvider mcpackage = mcpackage();
        if (mcpackage == null) {
            return;
        }
        mcpackage.update(apply).thenAccept(report -> log(report, log));
    }

    private static void log(UpdateReport report, Logger log) {
        log.info(report.summary());
        for (UpdateReport.Entry entry : report.entries()) {
            if (entry.status() == UpdateReport.Status.AVAILABLE) {
                log.info(entry.installed().projectId() + " " + entry.installed().version() + " to " + entry.latest());
            }
        }
    }

    /** The API of MCPackage, or null when it is missing or switched off. Looked up at every call. */
    private static MCPackageProvider mcpackage() {
        return Bukkit.getPluginManager().isPluginEnabled("MCPackage")
                ? Bukkit.getServicesManager().load(MCPackageProvider.class) : null;
    }
}
```

2. The function of `io.github.mcseere.mcpackage.common.MCPackageProvider`:

   `CompletableFuture<UpdateReport> update(boolean apply)`

   Updates load on the next restart. A check with `false` downloads nothing, but it corrects a record whose jar was
   replaced by hand. Do not start a second run before the first one completed.

3. `io.github.mcseere.mcpackage.common.service.UpdateReport(boolean applied, List<Entry> entries, String error)`, with
   `long count(Status status)`, `String summary()` and `List<String> lines()`. The future completes normally. A run that
   could not start has a non empty `error()`.

- `UpdateReport.Entry(InstalledPackage installed, String latest, UpdateReport.Status status, String message)`
- `UpdateReport.Status`: `UP_TO_DATE`, `AVAILABLE`, `UPDATED`, `SKIPPED`, `FAILED`
- `io.github.mcseere.mcpackage.api.model.InstalledPackage(PlatformType platform, String projectId, String versionId, String version, String fileName, String installedAt)`

4. Every function may be called on any thread, including a game or region thread. A future completes on a
background thread, so do not touch a player or a world in the callback. Go back first. On PaperMC and Folia:
`player.getScheduler().run(plugin, task -> player.sendMessage(text), null);`. On SpigotMC:
`Bukkit.getScheduler().runTask(plugin, () -> player.sendMessage(text));`.

## Without MCPackage

`run` returns without doing anything.

## Verification

1. With one recorded plugin call `run(false, log)`. The summary counts it.
2. Make no other change. No file in `plugins/` changed.
