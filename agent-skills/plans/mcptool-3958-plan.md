# Implementation Plan: tools declared with `@McpTool`, Spring Boot idioms

Source spec: [`../SPEC-mcptool-3958.md`](../SPEC-mcptool-3958.md)
Decision: [`../decisions/ADR-mcptool-3958-annotations.md`](../decisions/ADR-mcptool-3958-annotations.md)
Tasks: [`mcptool-3958-todo.md`](mcptool-3958-todo.md)

## Overview
Freeze first what the model reads for each of the 8 catalog versions, then replace the hand-made catalog by `@McpTool` classes (v1 in production, the seven others in test sources behind profiles), then move settings to `@ConfigurationProperties` records and the MockMvc tests to `MockMvcTester`. No model call except one live check with Haiku on v1 at the end.

## Architecture Decisions
- **Characterization before refactoring.** The tools as the model receives them (name, description, input schema without `$schema`) are captured from the old catalog for the 8 versions and committed with their test, green on the old code.
- **Fingerprint without `$schema`.** `tool-choice` change first, with its own test, so the choice cassette stays valid across the switch.
- **One switch commit.** Annotated v1 tools and variant classes replace `McpTools`, `TicketingCatalog`, `ToolService` together: both cannot be served at the same time (same tool names).
- **Variants shared as a test-jar.** `server-tests` and `agent` start variants through `example.variants.CatalogVariants.start(version, args…)`.

## Dependency Graph
```
spec, ADR, plan (T1)
  ├── characterization of the 8 catalogs (T2)
  ├── R2 structure test (T3)
  └── fingerprint without $schema in tool-choice (T4)
          └── switch to @McpTool + variants in test sources (T5)
                  ├── @ConfigurationProperties records (T6)
                  ├── MockMvcTester in R4 and R10 (T7)
                  └── verify, AOT, PIT, replays, Haiku check, docs (T8)
```

## Risks and Mitigations
| Risk | Impact | Mitigation |
|---|---|---|
| The generated schema differs from the hand-made one (order, nullable types, extra keys) | High: measures invalid | Characterization test on the 8 versions; WireMock cassettes compare the request byte for byte |
| `$schema` changes the cassette fingerprint | High: every replay stale | `tool-choice` drops it, test first |
| A variant duplicates a v1 text with a typo | Medium | The characterization files cover every tool of every version |
| Another bench runs on the workstation | Low | `memory_pressure -Q` before each build, no parallel heavy build |
