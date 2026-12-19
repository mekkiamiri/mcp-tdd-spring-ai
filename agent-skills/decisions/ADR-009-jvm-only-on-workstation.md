# ADR-009: JVM only on the workstation, native image in CI

## Status
Accepted

## Date
2026-12-19

## Context
A native build takes more than 12 GB on the development laptop.

## Decision
Locally: JVM and the AOT check (`-Pnative package`, then `-Dspring.aot.enabled=true`). In CI: `-PnativeTest`, `native:compile` and a smoke test of the binary (`pr.yml`, job `native`).

## Consequences
The native job was not run before the first PR ([`IMPOSSIBLE.md`](../../IMPOSSIBLE.md)).
