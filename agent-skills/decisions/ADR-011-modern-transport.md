# ADR-011: MCP MODERN transport (spec 2026-07-28) instead of STATELESS (spec 2025-11-25)

## Status
Accepted

## Date
2026-12-19

## Context
The current spec removes the session and `initialize`; the talk must show it. Keeping both transports doubled clients, witness server and cassettes.

## Decision
`spring.ai.mcp.server.protocol=MODERN`, tools as `List<McpSyncTool>`, clients from `io.modelcontextprotocol.modern.client`, conformance with `--spec-version 2026-07-28`. The old transport is not kept.

## Consequences
The modern server lists tools sorted by name: WireMock cassettes were re-recorded (`resultats/20261219-modern/`).
