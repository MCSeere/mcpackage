---
name: mcpackage-install-plugin
description: Lets another plugin download a server plugin into the plugins folder through MCPackage, to load on the next restart. Use it when your plugin installs plugins for an administrator.
metadata:
  tags: agents/skill plugin/mcpackage
  updated: "2026-12-26"
---

# Install a Plugin with MCPackage

This skill installs one project from GitHub, GitLab, Modrinth, Hangar or SpigotMC.

## When to Use

- Your plugin installs a plugin the server does not have.

Not for updating a plugin MCPackage already recorded.

## Prerequisites

- Java 25, and a plugin for SpigotMC, PaperMC or Folia.
- The server runs MCPackage 0.17.0 or newer with MCLibs 0.13.0 or newer.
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
    compileOnly 'io.github.mcseere:mcpackage-api:0.22.0'
    compileOnly 'io.github.mcseere:mcpackage-common:0.22.0'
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
import io.github.mcseere.mcpackage.common.service.InstallReport;

import org.bukkit.Bukkit;

import java.util.logging.Logger;

/** The only class of this plugin that installs with MCPackage. */
public final class PluginInstaller {

    /** Installs the newest version and records it. Check the permission of the caller before. */
    public void install(PlatformType platform, String projectId, Logger log) {
        MCPackageProvider mcpackage = mcpackage();
        if (mcpackage == null) {
            return;
        }
        mcpackage.install(platform, projectId, null, null, true).thenAccept(report -> log(report, log));
    }

    private static void log(InstallReport report, Logger log) {
        log.info(report.summary());
        report.lines().forEach(log::info);
        if (report.success() && !report.missing().isEmpty()) {
            log.warning("Install these too: " + String.join(", ", report.missing()));
        }
    }

    /** The API of MCPackage, or null when it is missing. Looked up at every call. */
    private static MCPackageProvider mcpackage() {
        return Bukkit.getPluginManager().isPluginEnabled("MCPackage")
                ? Bukkit.getServicesManager().load(MCPackageProvider.class) : null;
    }
}
```

2. The function of `io.github.mcseere.mcpackage.common.MCPackageProvider`:

   `CompletableFuture<InstallReport> install(PlatformType platform, String projectId, String version, String targetFile, boolean record)`

   | Argument | Meaning |
   |---|---|
   | `version` | Version or tag. `null` or blank takes the newest. |
   | `targetFile` | Exact jar name the version lists. `null` or blank takes the only jar, or lets the AI that MCPackage is configured with choose between several (the first jar when it cannot). |
   | `record` | `true` writes the install record, so updating and uninstalling know the plugin. Pass `true` unless you record it yourself later. |

   A project that is already recorded, or a plugin that is already installed, is skipped. The jar loads on the next
   restart. `platform` and `projectId` are never `null`.

3. `io.github.mcseere.mcpackage.common.service.InstallReport`: failures complete the future normally.

- `boolean success()`: the jar is in the plugins folder. `boolean skipped()`: already installed, nothing changed.
- `String message()` also says whether the jar matched the checksum the platform lists, or `NOT VERIFIED` when it lists none. `String summary()`, `List<String> lines()`.
- `Optional<InstalledPackage> record()`: what was installed, empty otherwise. `boolean recorded()`: whether it was written.
- `List<String> missing()`: required plugins the server does not have. `List<PackageDependency> dependencies()`.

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

`install` returns without doing anything. Tell the administrator that MCPackage is needed.

## Verification

1. On a test server call `install(PlatformType.MODRINTH, "luckperms", log)`. The jar appears in `plugins/`.
2. Call it again. The report says it is already installed.
