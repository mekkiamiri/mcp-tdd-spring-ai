# ADR-007: Agent taken from the `agent-tdd` study rather than written for the occasion

## Status
Accepted

## Date
2026-12-19

## Context
The study built a LangGraph4j agent test-first with `ScriptedChatModel` (`spring-ai-agent-test` 0.8.1, incubator) and found two traps.

## Decision
Reuse that agent in `agent/`.

## Consequences
The code shown ran test-first; both traps (options merge dropping the tools, checkpoints released at the end of a run) are in the README.
