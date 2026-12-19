# ADR-003: Tests that call a model carry `@Tag("model")` and are excluded from `verify`

## Status
Accepted

## Date
2026-12-19

## Context
A pull request must neither cost money nor depend on a model.

## Decision
Tag model tests `@Tag("model")`; the parent pom excludes the group by default (`<excluded>model</excluded>`); `nightly.yml` runs them with a secret.

## Alternatives Considered
- Run model tests on every PR: rejected, cost and flakiness on every push.

## Consequences
`./mvnw verify` is free and offline; the night run (`-Dexcluded=none -Dgroups=model`) sees what replay cannot.
