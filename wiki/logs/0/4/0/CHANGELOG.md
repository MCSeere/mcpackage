# Changelog — 0.4.0

**Released:** 2026-10-26

Logging moves to MCLog: MCPackage stops keeping a run log of its own, and its `agents`
block follows the ecosystem's nine-modality layout.

## Changed

- The `agents` block in `config.yml` is `token` plus one model per modality — `text`,
  `image`, `video`, `speech`, `decisions`, `embeddings`, `rerank`, `transcription`,
  `audio` — all `global` by default. `global` resolves per key from MCAgents; an older
  `agents.model` is read as the `text` model (#19).

## Removed

- The daily run log `plugins/MCPackage/logs/{date}.md`, the agent-written log entries
  and the `agent.write_logs` key. Every run is still reported to its sender in chat;
  existing `logs/` folders are left untouched (#18).
