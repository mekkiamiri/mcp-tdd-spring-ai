# ADR-005: R10 tested with a WireMock issuer serving OpenID discovery and the public key

## Status
Accepted

## Date
2026-12-19

## Context
With `public-key-location`, Spring Boot ignores the key as soon as `issuer-uri` is set and fetches the OpenID discovery document.

## Decision
The test keeps the production configuration (`issuer-uri` + `audiences`) and starts a WireMock issuer (`tests.r10.Tokens`).

## Alternatives Considered
- `public-key-location` in tests only: rejected, it tests a configuration production does not use.

## Consequences
Eight security scenarios run without network; the trap without `audiences` is tested (`DefaultAudienceTest`).
