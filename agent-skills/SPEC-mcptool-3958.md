# Spec Delta: tools declared with `@McpTool`, Spring Boot idioms

Status: implemented on branch `refactor/mcptool-annotations`, to be reviewed by the author

Original spec: [`SPEC.md`](SPEC.md). Decision: [`ADR-mcptool-3958`](decisions/ADR-mcptool-3958-annotations.md).

## Objective

A Spring developer reading `club-server` must recognise how Spring AI 2.1 declares MCP tools. Slide 3 of the talk shows `@McpTool` and `@McpToolParam` on a component; the repository must be written the same way. What the model reads must not move: the measured numbers stay valid.

## Current Behavior

- Tools come from a hand-made catalog (`TicketingCatalog`, `ToolSpec`, `ToolField`, constants `REFUND_V1`, `REFUND_V3`…), turned into `List<McpSyncTool>` beans in `McpTools`, dispatched by name in `ToolService`.
- `catalog.version` switches between 8 catalog versions inside the production jar (v1, v1.1, v2, v3, v1-neutral, v1.1-bis, v1.1-discreet, v4).
- Settings read with `@Value` in four places (`catalog.version`, `errors`, `ticketing.purchased`, `club.security.*`, `club.transport.*`).
- `RegistrationTest` (R2) reads a piece of the refund description.
- R4 and R10 tests use `MockMvc` with Hamcrest matchers.

## New Behavior

1. **Production tools.** `TicketingTools`, a `@Component` with three `@McpTool` methods (`search_match`, `refund_ticket`, `exchange_ticket`) and `@McpToolParam` parameters, delegating to `TicketOffice`. Names, descriptions, parameter names, parameter descriptions and required lists are the v1 ones, byte for byte.
2. **Variants out of production.** The seven other catalogs are tool classes in the test sources of `club-server` (package `example.variants`), each behind a Spring profile named after the version (`v3`, `v1.1-bis`…), started by a test application `CatalogVariants` (published to the other modules as a `test-jar`). `-Dclub.catalog=<version>` keeps working in the tests; the server for a measure on a variant starts with `spring-boot:test-run`.
3. **What the model reads is frozen per version.** A characterization test compares, for each of the 8 versions, the tools as the model receives them (name, description, input schema without `$schema`) with files captured from the hand-made catalog before the change.
4. **Fingerprint.** `tool-choice` drops the root `$schema` keyword before computing the catalog fingerprint: Spring AI adds it to annotated tools, the Anthropic client removes it before the call, the model never reads it. Existing cassettes keep their fingerprints.
5. **R5.** The approved `tools/list` is approved again: Spring AI adds `title` (the tool name) and `$schema`; nothing the model reads changes.
6. **R2.** Structure only: the three tool names and the required parameters, no sentence of the description.
7. **Spring idioms.** `@ConfigurationProperties` records (`ticketing.*`, `club.security.*`, `club.transport.*`), `@ConditionalOnBooleanProperty`, `MockMvcTester` with AssertJ in R4 and R10. The property `errors` becomes `ticketing.errors`; `catalog.version` disappears.

## Success Criteria

- No `TicketingCatalog`, `ToolSpec`, `ToolField`, `ToolService`, `CatalogVersion`, `McpTools` or `@Value` left in `club-server/src/main`.
- Characterization test green on the 8 versions, before and after the change.
- `./mvnw clean verify` green without a key; R7/R8 replays (choice cassette, WireMock, agent) green on v1 and stale on v3, v1-neutral, v1.1-bis as before.
- AOT check on the JVM: the jar built with `-Pnative package` starts with `-Dspring.aot.enabled=true` and serves the three tools.
- PIT on the modified `club-server` code and on `tool-choice`: at least 80 %.
- One live check with Haiku on v1 (5 attempts, under 0.05 $): same choices as the recorded cassette.

What must NOT change: tool behaviour and reply texts, the domain (`TicketOffice`), the transport, the versions of Java, Spring Boot, Spring AI, MCP SDK and LangGraph4j, the cassettes.
