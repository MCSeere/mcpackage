---
name: mcpackage-search-plugins
description: Lets another plugin search GitHub, GitLab, Modrinth, Hangar and SpigotMC for server plugins through MCPackage. Use it when your plugin needs to find a plugin and its project id.
metadata:
  tags: agents/skill plugin/mcpackage
  updated: "2026-12-24"
---

# Search for Plugins with MCPackage

MCPackage searches the plugin platforms. This skill finds projects and the id that the other MCPackage calls need.

## When to Use

- Your plugin shows search results, or needs the project id of a plugin.

Not for reading the versions of a project you already know.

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
    compileOnly 'io.github.mcseere:mcpackage-api:0.16.1'
    compileOnly 'io.github.mcseere:mcpackage-common:0.16.1'
}
```

- Never shade these libraries into your jar. The server already runs them.

## Steps

1. Add this class:

```java
package com.example.yourplugin;

import io.github.mcseere.mcpackage.api.model.PackageInfo;
import io.github.mcseere.mcpackage.api.model.PlatformType;
import io.github.mcseere.mcpackage.common.MCPackageProvider;
import io.github.mcseere.mcpackage.common.service.SearchReport;

import org.bukkit.Bukkit;

import java.util.List;
import java.util.Set;
import java.util.logging.Logger;

/** The only class of this plugin that searches with MCPackage. */
public final class PluginSearch {

    /** Searches every platform that is switched on, except SpigotMC, which takes only an author id. */
    public void searchAll(String query, Logger log) {
        MCPackageProvider mcpackage = mcpackage();
        if (mcpackage == null) {
            return;
        }
        List<PlatformType> platforms = mcpackage.platforms().stream()
                .filter(platform -> platform != PlatformType.SPIGOTMC)
                .toList();
        mcpackage.search(query, 5, platforms).thenAccept(report -> log(report, log));
    }

    /** Searches Modrinth only. */
    public void searchModrinth(String query, Logger log) {
        MCPackageProvider mcpackage = mcpackage();
        if (mcpackage == null) {
            return;
        }
        mcpackage.searchPlatform(PlatformType.MODRINTH, query, 5).whenComplete((found, failure) -> {
            if (failure != null) {
                log.warning("Search failed: " + failure.getMessage());
                return;
            }
            for (PackageInfo info : found) {
                log.info(info.projectId() + " " + info.name());
            }
        });
    }

    private static void log(SearchReport report, Logger log) {
        report.results().forEach((platform, found) ->
                found.forEach(info -> log.info(platform.id() + " " + info.projectId())));
        report.errors().forEach((platform, why) -> log.warning(platform.displayName() + ": " + why));
    }

    /** The API of MCPackage, or null when it is missing or switched off. Looked up at every call. */
    private static MCPackageProvider mcpackage() {
        return Bukkit.getPluginManager().isPluginEnabled("MCPackage")
                ? Bukkit.getServicesManager().load(MCPackageProvider.class) : null;
    }
}
```

2. The functions of `io.github.mcseere.mcpackage.common.MCPackageProvider`:

- `Set<PlatformType> platforms()`: the platforms switched on in `config.yml`. Answers at once.
- `CompletableFuture<SearchReport> search(String query, int limit, Collection<PlatformType> platforms)`: `limit` is per
  platform. A platform that is off or fails is in `errors()`; the future still completes normally.
- `CompletableFuture<List<PackageInfo>> searchPlatform(PlatformType platform, String query, int limit)`: best match
  first. The future fails when the platform is off or the request fails.

   On SpigotMC the query is a numeric author id, not free text. No argument may be `null`.

3. The types:

`io.github.mcseere.mcpackage.api.model.PlatformType` is `GITHUB`, `GITLAB`, `MODRINTH`, `HANGAR` or `SPIGOTMC`.
`id()` gives `github`, `gitlab`, `modrinth`, `hangar`, `spigotmc`. `displayName()` gives the name to show.
`PlatformType.fromId(String)` returns `Optional<PlatformType>` for a typed id.

A project id is what the platform itself uses: `owner/repo` on GitHub, a numeric id or `group/project` on GitLab,
a slug or id on Modrinth, `author/slug` on Hangar, a numeric resource id on SpigotMC.

- `io.github.mcseere.mcpackage.common.service.SearchReport(String query, Map<PlatformType, List<PackageInfo>> results, Map<PlatformType, String> errors)`, with `int total()` and `String summary()`.
- `io.github.mcseere.mcpackage.api.model.PackageInfo(PlatformType platform, String projectId, String name, String author, String description, String url, long downloads)`.
  Text is empty when unknown, `downloads` is `-1` when unknown.

4. Every function may be called on any thread, including a game or region thread. A future completes on a
background thread, so do not touch a player or a world in the callback. Go back first. On PaperMC and Folia:
`player.getScheduler().run(plugin, task -> player.sendMessage(text), null);`. On SpigotMC:
`Bukkit.getScheduler().runTask(plugin, () -> player.sendMessage(text));`.

## Without MCPackage

Both methods return without doing anything. MCPackage is also absent while `enable` is `false` in its config.

## Verification

1. Call `searchModrinth("luckperms", log)`. The log lists a project `luckperms`.
2. Remove MCPackage and start again. Your plugin starts with no error.
