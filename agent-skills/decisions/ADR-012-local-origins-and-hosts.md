# ADR-012: Local origins and hosts allowed explicitly

## Status
Accepted

## Date
2026-12-19

## Context
The default header validator of the modern transport refuses every origin, even `http://localhost`. `NOOP` would reopen the DNS rebinding hole.

## Decision
Bean `DnsRebindingProtection` allows localhost, 127.0.0.1 and [::1], configurable with `MCP_ORIGINS` and `MCP_HOSTS`.

## Consequences
A deployment behind a domain name must set both variables (`tests.r4.DnsRebindingProtectionTest`).
