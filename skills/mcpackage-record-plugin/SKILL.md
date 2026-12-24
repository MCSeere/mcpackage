---
name: mcpackage-record-plugin
description: Lets another plugin record a jar that is already in the plugins folder, so MCPackage updates and uninstalls it. Use it when your plugin put the jar there itself, or installed it without a record.
metadata:
  tags: agents/skill plugin/mcpackage
  updated: "2026-12-24"
---

# Record an Installed Jar with MCPackage

MCPackage only updates and uninstalls plugins it has a record of. This skill writes that record.

## When to Use

- A jar from GitHub, GitLab, Modrinth, Hangar or SpigotMC is in the plugins folder and has no record.

Not needed after an install that asked MCPackage to record it.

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

import io.github.mcseere.mcpackage.api.ProviderException;
import io.github.mcseere.mcpackage.api.model.InstalledPackage;
import io.github.mcseere.mcpackage.api.model.PlatformType;
import io.github.mcseere.mcpackage.common.MCPackageProvider;

import org.bukkit.Bukkit;

import java.time.Instant;
import java.util.concurrent.CompletionException;
import java.util.logging.Logger;

/** The only class of this plugin that writes MCPackage records. */
public final class PluginRecorder {

    /** @param fileName the jar in the plugins folder, such as LuckPerms.jar */
    public void record(PlatformType platform, String projectId, String version, String fileName, Logger log) {
        MCPackageProvider mcpackage = mcpackage();
        if (mcpackage == null) {
            return;
        }
        InstalledPackage installed = new InstalledPackage(platform, projectId, version, version, fileName,
                Instant.now().toString());
        mcpackage.recordPackage(installed).whenComplete((done, failure) ->
                log.info(failure == null ? "Recorded " + fileName : reason(failure)));
    }

    private static String reason(Throwable failure) {
        Throwable cause = failure instanceof CompletionException && failure.getCause() != null ? failure.getCause() : failure;
        return cause instanceof ProviderException refused ? refused.reason() + ": " + refused.getMessage() : String.valueOf(cause);
    }

    /** The API of MCPackage, or null when it is missing or switched off. Looked up at every call. */
    private static MCPackageProvider mcpackage() {
        return Bukkit.getPluginManager().isPluginEnabled("MCPackage")
                ? Bukkit.getServicesManager().load(MCPackageProvider.class) : null;
    }
}
```

2. The function of `io.github.mcseere.mcpackage.common.MCPackageProvider`:

   `CompletableFuture<Void> recordPackage(InstalledPackage record)`

   It replaces an earlier record of the same project on the same platform. The future fails with `NOT_FOUND` when no
   such jar lies directly in the plugins folder, and with `STORAGE` when the record cannot be written.

3. `io.github.mcseere.mcpackage.api.model.InstalledPackage(PlatformType platform, String projectId, String versionId, String version, String fileName, String installedAt)`.
   `versionId` is what the platform calls the version; pass the version when you do not know it. `fileName` is a plain
   file name. `installedAt` is an ISO-8601 instant.

4. `io.github.mcseere.mcpackage.api.model.PlatformType` is `GITHUB`, `GITLAB`, `MODRINTH`, `HANGAR` or `SPIGOTMC`.
`id()` gives `github`, `gitlab`, `modrinth`, `hangar`, `spigotmc`. `displayName()` gives the name to show.
`PlatformType.fromId(String)` returns `Optional<PlatformType>` for a typed id.

A project id is what the platform itself uses: `owner/repo` on GitHub, a numeric id or `group/project` on GitLab,
a slug or id on Modrinth, `author/slug` on Hangar, a numeric resource id on SpigotMC.

5. A failed future holds `io.github.mcseere.mcpackage.api.ProviderException`, often wrapped in a `CompletionException`.
`reason()` is `NOT_FOUND`, `RATE_LIMITED`, `UNAUTHORIZED`, `NETWORK`, `INVALID_RESPONSE`, `UNSUPPORTED` (the platform
is switched off), `INVALID_INPUT` or `STORAGE`. The message is safe to show.

6. Every function may be called on any thread, including a game or region thread. A future completes on a
background thread, so do not touch a player or a world in the callback. Go back first. On PaperMC and Folia:
`player.getScheduler().run(plugin, task -> player.sendMessage(text), null);`. On SpigotMC:
`Bukkit.getScheduler().runTask(plugin, () -> player.sendMessage(text));`.

## Without MCPackage

`record` returns without doing anything.

## Verification

1. Put a jar in `plugins/` and call `record` with its file name. The log says `Recorded`.
2. Call it with `../server.jar`. The log shows `NOT_FOUND`.
