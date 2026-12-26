---
name: add-provider-function
description: Adds one public function to MCPackageProvider, the API file of MCPackage, with its test and its user skill. Use when another plugin, a command or an AI tool needs something the provider does not offer yet.
metadata:
  tags: agents/skill area/api
  related: "module-boundaries"
  updated: "2026-12-24"
---

# Add a Provider Function

Outcome: one new function in `MCPackageProvider` that other plugins, commands and AI tools can call.

## When to Use

- Another plugin needs data or an action of MCPackage.
- A command or tool would otherwise reach a service, a platform provider or the record store on its own.

## Steps

1. **Pick the class that does the work**, under `common/src/main/java/io/github/mcseere/mcpackage/common/service/`.

   | The function | The work goes in |
   |---|---|
   | asks one platform | `PlatformQueries` |
   | reads or writes install records | `RecordService` |
   | saves or completes the versions a person names | `NoteService` |
   | searches, installs, uninstalls or updates | `SearchService`, `InstallService`, `UninstallService`, `UpdateService` |
   | needs the live server | a JDK functional interface or a small interface in `common`, given to the provider's constructor by `MCPackageLifecycle`, as `pluginInstalled` is |
   | anything else | a new class there, added to the `PackageServices` record and built in `MCPackageRuntime.create` |

   Platform providers (`IPlatformProvider` and its classes) stay about one platform only.

2. **Add the function** to `common/src/main/java/io/github/mcseere/mcpackage/common/MCPackageProvider.java`. It guards at most once, then makes one call. No loop, stream, cache, lock, log, request or scheduling.
   ```java
   public CompletableFuture<Optional<InstalledPackage>> installedPackage(PlatformType platform, String projectId) {
       return this.services.get().records().find(platform, projectId);
   }
   ```
   Call `this.services.get()` on every use and keep no service in a field: `/package reload` swaps them.
3. **Javadoc it there and nowhere else:** what it does, each parameter and whether it may be `null`, what the result or future holds, when it fails. The class comment covers threads: every function may be called on a game thread and never waits for the network. A function that reads records returns a future, because they may be on the central server.
4. **It checks no permission.** Say so in the Javadoc of a function that changes the server. The command or tool that calls it checks the node first.
5. **Use it.** Handlers and tools get the provider through their constructors.
6. **Test the class that does the work** under `common/src/test/java`. `MCPackageProviderTest` reads the provider's source and fails when work was put in it.
7. **Update the user skill** in the same commit: add the exact signature to the `skills/mcpackage-{verb}-{noun}/SKILL.md` of that job, or add a folder for a new job in the shape of the others. The website publishes them, so write only what a caller needs and compile each Java example.
8. **Update the rest** when it applies: the Developer API section of `README.md`. A changed or removed function breaks other plugins: write it in the history entry for the changelog.

## Verification

- `./gradlew build` ends with `BUILD SUCCESSFUL`. It needs `GITHUB_ACTOR` and `GITHUB_TOKEN`, for the MCLibs libraries on GitHub Packages.
- Every public function of `MCPackageProvider` is in a file under `skills/` with the same signature.
