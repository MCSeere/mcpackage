# Changelog: 0.26.0

**Released:** 2027-01-02

MCPackage can update itself and MCLibs.

## Added

- MCPackage records itself and MCLibs from the start, so `/package list` names them and `/package update` covers them.

## Changed

- Neither can be uninstalled with MCPackage.

## Upgrading

Stop the server, replace the jar and start it.
