# ADR-004: `spring-ai-mcp` in `compile` scope in `club-server`

## Status
Accepted

## Date
2026-12-19

## Context
In the study repository, `spring-ai-mcp` was in `test` scope: every test passed, but the packaged jar failed with `NoClassDefFoundError: org/springframework/ai/mcp/customizer/McpServerCustomizer`.

## Decision
`compile` scope, and a CI step that starts the packaged jar.

## Consequences
`java -jar` starts in 0.9 s (`resultats/20261219/jar-demarrage.txt`). A test that starts the jar sees what `@SpringBootTest` does not.
