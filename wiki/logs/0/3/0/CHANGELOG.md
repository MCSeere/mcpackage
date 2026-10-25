# Changelog — 0.3.0

**Released:** 2026-10-25

MCPackage's agent runs on a model and OpenRouter key chosen in its own `config.yml`,
and by default shares whatever MCAgents is configured with.

## Added

- An `agents` block in `config.yml`, `model: global` and `token: global`. `global`
  resolves at runtime from MCAgents' `agents.model` and `agents.token` (MCAgents 6.2.0;
  older builds answer with their default model and server key); any other value is
  used as written (#15).

## Changed

- Agent-written log entries run on the model and key the `agents` block resolves to,
  instead of always on MCAgents' server credential (#15).
