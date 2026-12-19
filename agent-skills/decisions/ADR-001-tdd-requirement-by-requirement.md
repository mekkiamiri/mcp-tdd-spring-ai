# ADR-001: The repository follows TDD, requirement by requirement (R1 to R13)

## Status
Accepted

## Date
2026-12-19

## Context
The talk promises that every requirement of an MCP server has a test that goes red, then green. The repository is the proof shown on stage.

## Decision
One test package per requirement in `server-tests` (`tests.r1` to `tests.r12`); the red test is written and run first.

## Alternatives Considered
- One test class per layer (unit, integration, model): rejected, the audience could not map a test to a requirement.

## Consequences
Each requirement has a package, a command and a cost in the README. R13 has no package ([`IMPOSSIBLE.md`](../../IMPOSSIBLE.md)).
