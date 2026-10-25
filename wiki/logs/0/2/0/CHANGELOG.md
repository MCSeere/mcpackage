# Changelog — 0.2.0

**Released:** 2026-10-25

The AI agent now decides which file of a release is downloaded and records each install
itself, and the tool classes are grouped by platform.

## Breaking changes

- `IPlatformProvider#download` takes a `targetFile`, the exact name of one of the
  version's files; a provider no longer guesses a jar and fails when the name is not
  listed (#11).
- `PackageToolPort#install` takes the target file, and the port gains `recordPackage`
  (#11, #12).
- The concrete tool classes moved to `io.github.mcseere.mcpackage.tools.{platform}`;
  tool names are unchanged (#10).

## Added

- Five record tools, `mcpackage_{platform}_record` (`project`, `version`, `file_name`,
  node `mcseere.mcpackage.install`), which write an installed jar into the platform's
  state file; twenty-five tools in all (#12).
- `PackageVersion#file` and `PackageVersion#fileNames` (#11).

## Changed

- The check-version tools list every file of a version, and the download tools require
  `target_file`, one of those names (#11).
- The download tools no longer write the state file; their answer names the record
  tool's arguments, so one install is never recorded twice (#12).
- `/package install` and `/package update` pick the version's jar themselves and, for
  install, record it in the same step, as before (#11, #12).
