# ADR-008: MCP conformance by `npx @modelcontextprotocol/conformance@0.2.0` with a list of expected failures

## Status
Accepted

## Date
2026-12-19

## Context
Neither Spring AI nor the published SDK ship a conformance check for a server.

## Decision
Run the official npm suite with `npx`, pinned to 0.2.0, and a list of expected failures (`conformance/expected-failures.yml`).

## Alternatives Considered
- A `package.json` and lockfile: rejected, one more file set to maintain for one command.

## Consequences
CI turns red on any new failure; known failures are listed with their cause in the README.
