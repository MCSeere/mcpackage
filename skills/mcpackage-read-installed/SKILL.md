---
name: mcpackage-read-installed
description: Lets another plugin read which plugins MCPackage installed, with platform, version and jar name. Use it to show the installed packages or to check one project.
metadata:
  tags: agents/skill plugin/mcpackage
  updated: "2026-12-24"
---

# Read the Installed Packages of MCPackage

This skill reads the install records. It does not list plugins that were put there by hand.

## When to Use

- You need to know whether MCPackage installed a project, and in which version.
- You complete a project id while somebody types.

## Prerequisites

- Java 25, and a plugin for SpigotMC, PaperMC or Folia.
- The server runs MCPackage 0.14.0 or newer with MCLibs 0.5.0 or newer. MCPackage ships switched off: set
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
    compileOnly 'io.github.mcseere:mcpackage-api:0.16.0'
    compileOnly 'io.github.mcseere:mcpackage-common:0.16.0'
}
```

- Never shade these libraries into your jar. The server already runs them.

## Steps

1. Add this class:

```java
package com.example.yourplugin;

import io.github.mcseere.mcpackage.api.model.InstalledPackage;
import io.github.mcseere.mcpackage.api.model.PlatformType;
import io.github.mcseere.mcpackage.common.MCPackageProvider;

import org.bukkit.Bukkit;

import java.util.List;
import java.util.logging.Logger;

/** The only class of this plugin that reads MCPackage records. */
public final class InstalledPlugins {

    /** Logs every record. */
    public void logAll(Logger log) {
        MCPackageProvider mcpackage = mcpackage();
        if (mcpackage == null) {
            return;
        }
        mcpackage.installedPackages().whenComplete((records, failure) -> {
            if (failure != null) {
                log.warning("Records could not be read: " + failure.getMessage());
                return;
            }
            for (InstalledPackage record : records) {
                log.info(record.platform().id() + " " + record.projectId() + " " + record.version());
            }
        });
    }

    /** Logs the installed version of one project. */
    public void logOne(PlatformType platform, String projectId, Logger log) {
        MCPackageProvider mcpackage = mcpackage();
        if (mcpackage == null) {
            return;
        }
        mcpackage.installedPackage(platform, projectId).thenAccept(found ->
                log.info(found.map(InstalledPackage::version).orElse("not installed by MCPackage")));
    }

    /** @return the project ids for tab completion; empty when they cannot be read at once */
    public List<String> complete(PlatformType platform) {
        MCPackageProvider mcpackage = mcpackage();
        return mcpackage == null ? List.of()
                : mcpackage.localPackages(platform).stream().map(InstalledPackage::projectId).toList();
    }

    /** The API of MCPackage, or null when it is missing or switched off. Looked up at every call. */
    private static MCPackageProvider mcpackage() {
        return Bukkit.getPluginManager().isPluginEnabled("MCPackage")
                ? Bukkit.getServicesManager().load(MCPackageProvider.class) : null;
    }
}
```

2. The functions of `io.github.mcseere.mcpackage.common.MCPackageProvider`:

- `CompletableFuture<List<InstalledPackage>> installedPackages()`: every record.
- `CompletableFuture<Optional<InstalledPackage>> installedPackage(PlatformType platform, String projectId)`: the id is
  compared ignoring case.
- `List<InstalledPackage> localPackages(PlatformType platform)`: answers at once. It may read a small file and never
  uses the network. It is empty when the server keeps records on a central server or they cannot be read, so empty
  does not mean nothing is installed.

   The two futures fail with `IllegalStateException`, wrapped in a `CompletionException`, when the records cannot be
   read. No argument may be `null`.

3. `io.github.mcseere.mcpackage.api.model.InstalledPackage(PlatformType platform, String projectId, String versionId, String version, String fileName, String installedAt)`.
   `installedAt` is an ISO-8601 instant.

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

Nothing is logged and `complete` returns an empty list.

## Verification

1. Install a project with `/package install`, then call `logAll(log)`. The log lists it.
2. Call `logOne` with a project that is not installed. The log says `not installed by MCPackage`.
