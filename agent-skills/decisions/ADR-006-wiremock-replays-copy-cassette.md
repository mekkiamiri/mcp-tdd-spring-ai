# ADR-006: WireMock replays read a copy of the cassette in `target/`

## Status
Accepted

## Date
2026-12-19

## Context
`resetMappings()` deletes the cassette files when WireMock serves them from `src/`.

## Decision
Replays copy the cassette to `target/` first; recording writes to `target/wiremock-recording`.

## Consequences
The tracked cassette never moves during tests (`WireMockReplayTest`, `AgentReplayTest`).
