---
name: mcpackage-read-versions
description: Lets another plugin read the newest or a named version of a plugin project, its files and its dependencies through MCPackage. Use it before installing, or to tell whether a newer version exists.
metadata:
  tags: agents/skill plugin/mcpackage
  updated: "2026-12-26"
---

# Read Versions and Dependencies with MCPackage

This skill reads what a project on GitHub, GitLab, Modrinth, Hangar or SpigotMC publishes. It changes nothing.

## When to Use

- You need the newest version, one named version, the files of a version or the plugins it depends on.

## Prerequisites

- Java 25, and a plugin for SpigotMC, PaperMC or Folia.
- The server runs MCPackage 0.17.0 or newer with MCLibs 0.12.0 or newer.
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
    compileOnly 'io.github.mcseere:mcpackage-api:0.20.0'
    compileOnly 'io.github.mcseere:mcpackage-common:0.20.0'
}
```

- Never shade these libraries into your jar. The server already runs them.

## Steps

1. Add this class:

```java
package com.example.yourplugin;

import io.github.mcseere.mcpackage.api.ProviderException;
import io.github.mcseere.mcpackage.api.model.PackageDependency;
import io.github.mcseere.mcpackage.api.model.PackageFile;
import io.github.mcseere.mcpackage.api.model.PackageVersion;
import io.github.mcseere.mcpackage.api.model.PlatformType;
import io.github.mcseere.mcpackage.common.MCPackageProvider;

import org.bukkit.Bukkit;

import java.util.concurrent.CompletionException;
import java.util.logging.Logger;

/** The only class of this plugin that reads versions with MCPackage. */
public final class PluginVersions {

    /** Logs the newest version of a project and its files. */
    public void newest(PlatformType platform, String projectId, Logger log) {
        MCPackageProvider mcpackage = mcpackage();
        if (mcpackage == null) {
            return;
        }
        mcpackage.latestVersion(platform, projectId)
                .thenAccept(found -> log(found, log))
                .exceptionally(failure -> {
                    log.warning(reason(failure));
                    return null;
                });
    }

    /** Logs one version and what it depends on. */
    public void named(PlatformType platform, String projectId, String version, Logger log) {
        MCPackageProvider mcpackage = mcpackage();
        if (mcpackage == null) {
            return;
        }
        mcpackage.version(platform, projectId, version)
                .thenAccept(found -> log(found, log))
                .thenCompose(done -> mcpackage.dependencies(platform, projectId, version))
                .thenAccept(needs -> {
                    for (PackageDependency dependency : needs) {
                        log.info(dependency.kind() + " " + dependency.name());
                    }
                })
                .exceptionally(failure -> {
                    log.warning(reason(failure));
                    return null;
                });
    }

    private static void log(PackageVersion found, Logger log) {
        log.info(found.projectId() + " " + found.version());
        for (PackageFile file : found.files()) {
            if (file.isJar()) {
                log.info(" jar " + file.name());
            }
        }
    }

    private static String reason(Throwable failure) {
        Throwable cause = failure instanceof CompletionException && failure.getCause() != null ? failure.getCause() : failure;
        return cause instanceof ProviderException refused ? refused.reason() + ": " + refused.getMessage() : String.valueOf(cause);
    }

    /** The API of MCPackage, or null when it is missing. Looked up at every call. */
    private static MCPackageProvider mcpackage() {
        return Bukkit.getPluginManager().isPluginEnabled("MCPackage")
                ? Bukkit.getServicesManager().load(MCPackageProvider.class) : null;
    }
}
```

2. The functions of `io.github.mcseere.mcpackage.common.MCPackageProvider`:

- `CompletableFuture<PackageVersion> latestVersion(PlatformType platform, String projectId)`
- `CompletableFuture<PackageVersion> version(PlatformType platform, String projectId, String version)`: `version` is a
  version number or tag.
- `CompletableFuture<List<PackageDependency>> dependencies(PlatformType platform, String projectId, String version)`:
  `version` may be `null` or blank for the newest. The list is empty when none are published.

3. The types:

`io.github.mcseere.mcpackage.api.model.PlatformType` is `GITHUB`, `GITLAB`, `MODRINTH`, `HANGAR` or `SPIGOTMC`.
`id()` gives `github`, `gitlab`, `modrinth`, `hangar`, `spigotmc`. `displayName()` gives the name to show.
`PlatformType.fromId(String)` returns `Optional<PlatformType>` for a typed id.

A project id is what the platform itself uses: `owner/repo` on GitHub, a numeric id or `group/project` on GitLab,
a slug or id on Modrinth, `author/slug` on Hangar, a numeric resource id on SpigotMC.

- `io.github.mcseere.mcpackage.api.model.PackageVersion(PlatformType platform, String projectId, String versionId, String version, String publishedAt, List<PackageFile> files)`.
  `versionId` is what the platform calls the version, `version` is what people read.
- `io.github.mcseere.mcpackage.api.model.PackageFile(String name, String url, long size, String hash)`, with `boolean isJar()`. `size` is `-1` when unknown. `hash` is `sha256:` or `sha512:` and the checksum in hexadecimal, and empty when the platform lists none.
- `io.github.mcseere.mcpackage.api.model.PackageDependency(String name, String projectId, DependencyKind kind)`.
  `projectId` is empty when the platform names only the plugin.
- `io.github.mcseere.mcpackage.api.model.DependencyKind`: `REQUIRED`, `OPTIONAL`, `INCOMPATIBLE`, `EMBEDDED`.

4. A failed future holds `io.github.mcseere.mcpackage.api.ProviderException`, often wrapped in a `CompletionException`.
`reason()` is `NOT_FOUND`, `RATE_LIMITED`, `UNAUTHORIZED`, `NETWORK`, `INVALID_RESPONSE`, `UNSUPPORTED` (the platform
is switched off), `INVALID_INPUT` or `STORAGE`. The message is safe to show.

5. Every function may be called on any thread, including a game or region thread. A future completes on a
background thread, so do not touch a player or a world in the callback. Go back first. On PaperMC and Folia:
`player.getScheduler().run(plugin, task -> player.sendMessage(text), null);`. On SpigotMC:
`Bukkit.getScheduler().runTask(plugin, () -> player.sendMessage(text));`.

## Without MCPackage

Both methods return without doing anything.

## Verification

1. Call `newest(PlatformType.MODRINTH, "luckperms", log)`. The log shows a version and at least one jar.
2. Use a project that does not exist. The log shows `NOT_FOUND`.
