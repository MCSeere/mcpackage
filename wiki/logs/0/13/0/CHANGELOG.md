# Changelog — 0.13.0

**Released:** 2026-12-23

MCPackage reads GitHub and GitLab with the clients in MCLibs. Commands, AI tools and
settings are the same.

## Changed

- MCPackage needs MCLibs 0.2.0 or newer.

## Removed

- From `mcpackage-common`: the `json` and `version` packages, and `HttpCall`, `HttpResult`,
  `HttpTransport` and `JdkHttpTransport`. Use the classes of the same name in
  `plugin-libs-common`.
- From `mcpackage-common`: `GithubProvider` and `GitlabProvider`. Use
  `GitHostProvider.github` and `GitHostProvider.gitlab`.

## Fixed

- A platform token is no longer sent to other sites that a release links or redirects to.

## Upgrading

1. Install MCLibs 0.2.0 or newer.
2. Replace the MCPackage jar and restart.
