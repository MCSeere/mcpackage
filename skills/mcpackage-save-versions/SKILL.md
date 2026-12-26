---
name: mcpackage-save-versions
description: Lets another plugin tell MCPackage which version of each plugin this server runs, so an update can compare them with the newest. Use it when your plugin knows the versions, also without knowing the project or the jar.
metadata:
  tags: agents/skill plugin/mcpackage
  updated: "2026-12-26"
---

# Tell MCPackage Which Versions Run

MCPackage keeps one text file per plugin that says which version this server runs. This skill writes those files.

## When to Use

- You know the names and versions of plugins on this server, and perhaps where they come from.

To record one jar whose project you know, `recordPackage` fits better.

## Prerequisites

- Java 25, and a plugin for SpigotMC, PaperMC or Folia.
- The server runs MCPackage 0.21.0 or newer with MCLibs 0.13.0 or newer.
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
    compileOnly 'io.github.mcseere:mcpackage-api:0.21.0'
    compileOnly 'io.github.mcseere:mcpackage-common:0.21.0'
}
```

- Never shade these libraries into your jar. The server already runs them.

## Steps

**MCPackage checks no permission here.** When a player or an AI asks for it, check that caller yourself before you call,
on the thread that owns the player.

1. Add this class:

```java
package com.example.yourplugin;

import io.github.mcseere.mcpackage.api.model.PlatformType;
import io.github.mcseere.mcpackage.api.model.PluginNote;
import io.github.mcseere.mcpackage.common.MCPackageProvider;

import org.bukkit.Bukkit;

import java.util.List;
import java.util.logging.Logger;

/** The only class of this plugin that tells MCPackage which versions run. */
public final class VersionReporter {

    /** @param economyVersion the version of MCEconomy on this server */
    public void report(String economyVersion, Logger log) {
        MCPackageProvider mcpackage = mcpackage();
        if (mcpackage == null) {
            return;
        }
        List<PluginNote> versions = List.of(
                PluginNote.of("MCEconomy", economyVersion, PlatformType.GITHUB, "MCClauneck/mceconomy"));
        mcpackage.saveVersions(versions).whenComplete((saved, failure) -> {
            if (failure != null) {
                log.warning("The versions were not saved: " + failure.getMessage());
                return;
            }
            saved.stream().filter(note -> !note.isComplete()).forEach(note -> log.info(note.name() + " cannot be updated yet"));
        });
    }

    /** The API of MCPackage, or null when it is missing. Looked up at every call. */
    private static MCPackageProvider mcpackage() {
        return Bukkit.getPluginManager().isPluginEnabled("MCPackage")
                ? Bukkit.getServicesManager().load(MCPackageProvider.class) : null;
    }
}
```

2. The function of `io.github.mcseere.mcpackage.common.MCPackageProvider`:

   `CompletableFuture<List<PluginNote>> saveVersions(List<PluginNote> plugins)`

   It replaces the file of each plugin. The future fails with a `ProviderException` when a name or a version is empty.
   It completes on a background thread, so go back through the scheduler before you touch a player or a world.

3. `io.github.mcseere.mcpackage.api.model.PluginNote.of(String name, String version, PlatformType platform, String project)`.
   `platform` and `project` may be `null`. Then they come from the earlier file, or from what another server that shares
   the database found. `isComplete()` is true when an update can work with the note: its platform, project and jar are known.

4. `io.github.mcseere.mcpackage.api.model.PlatformType` is `GITHUB`, `GITLAB`, `MODRINTH`, `HANGAR` or `SPIGOTMC`. A
   project is what the platform itself uses: `owner/repo` on GitHub, a numeric id or `group/project` on GitLab, a slug or
   id on Modrinth, `author/slug` on Hangar, a numeric resource id on SpigotMC.

## Without MCPackage

`report` returns without doing anything.

## Verification

1. Call `report` on a test server. `/mclibs files read MCPackage installed/MCEconomy.md` shows the version.
2. Run `/package update check`. The report lists MCEconomy.
