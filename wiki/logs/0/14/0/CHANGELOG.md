# Changelog — 0.14.0

**Released:** 2026-12-24

The developer API of MCPackage is now one class, `MCPackageProvider`, and the repository has a
guide for each job another plugin has with it. Commands, permission nodes, AI tools, settings and
stored records are the same.

## Added

- Developer API: `MCPackageProvider` in `io.github.mcseere:mcpackage-common`, on Bukkit's
  `ServicesManager`. It searches, reads versions and dependencies, installs, uninstalls, updates
  and reads or writes the install records. It checks no permission.
- `skills/` holds 7 short guides for developers and AI agents, such as installing a plugin. Each
  file is complete on its own.

## Changed

- Developer API: `PackageTools.all` also takes the provider, and `MCPackageRuntime` holds only the
  settings and the services.

## Removed

- Developer API: `MCPackagePlugin.runtime()` and `reloadRuntime()`, `InstallService.pluginsDirectory()`,
  and the `provider`, `installed`, `install` and `recordPackage` functions of `PackageToolPort`.

## Upgrading

- Replace the MCPackage jar and restart. MCLibs 0.2.0 or newer is still required.
- Plugins that used `MCPackagePlugin.runtime()`: load `MCPackageProvider` from the `ServicesManager`.
