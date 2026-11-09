# Changelog — 0.9.0

**Released:** 2026-11-09

A minor release. MCPackage can uninstall what it installed, and never installs a plugin
a second time from another platform.

## Added

- `/package uninstall <platform> <project>` and the `mcseere.mcpackage.uninstall` node:
  removes the record now, discards a staged update, and marks the jar in
  `plugins/MCPackage/uninstall/`; the jar is deleted when the server stops and when
  MCPackage next loads (#42).
- `PackageStates.remove`, in the file store and the central store (#42).

## Changed

- An install reads the downloaded jar's plugin name and is skipped when a jar in
  `plugins/` already declares it, whichever platform installed it or by hand; the report
  names the owner and the download is deleted. This covers the AI download tools too (#41).

## Upgrading

Drop in the new jar. With `database.type: central`, update server-expressjs to 0.4.0
first: older servers have no route to remove a record, so `/package uninstall` reports
that the record could not be removed and changes nothing.
