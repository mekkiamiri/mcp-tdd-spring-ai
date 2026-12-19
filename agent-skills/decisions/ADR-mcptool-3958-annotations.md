# ADR-mcptool-3958: Tools declared with `@McpTool`, catalog variants in test sources behind profiles

## Status
Proposed (to be reviewed by the author)

## Date
2026-12-20

## Context
The club server built its tools from a hand-made catalog (`TicketingCatalog`, `ToolSpec`, `ToolField`) and switched between 8 versions with `catalog.version` inside the production jar. No Spring developer writes tools this way; slide 3 shows `@McpTool`. The versions other than v1 exist only for the measures and the stale-cassette tests, and must stay reproducible without changing what the model reads.

Checked in the Spring AI 2.1.1 sources (`spring-ai-mcp-annotations`, `spring-ai-autoconfigure-mcp-server-common`, `spring-ai-anthropic`):
- `org.springframework.ai.mcp.annotation.McpTool` (`name`, `description`, `title`, `annotations`…) and `McpToolParam` (`description`, `required`, `header`; no `name`). With `protocol=MODERN`, `ModernServerSpecificationFactoryAutoConfiguration` turns every bean with `@McpTool` methods into `McpSyncTool`.
- The JSON property of a parameter is the Java parameter name (`McpJsonSchemaGenerator`, `AbstractMcpToolMethodCallback`). To keep `ticket_number` on the wire, the parameter is named `ticket_number`.
- `description` is used as written: no placeholder resolution, so texts cannot be moved to properties.
- The generated schema adds `$schema` at the root and the tool gets `title` = name. `AnthropicChatModel` drops `$schema` and never sends `title`: the request to the model is unchanged.

## Decision
- Production: one `@Component` (`TicketingTools`) with three `@McpTool` methods delegating to `TicketOffice`.
- Variants: one tool class per catalog in `club-server/src/test/java/example/variants`, each behind a Spring profile named after its version, started by the test application `CatalogVariants`, which scans the production package but leaves out `TicketingTools` (v4 imports it back and adds `transfer_ticket`). The module publishes them as a `test-jar` for `server-tests` and `agent`. A measure on a variant starts the server with `./mvnw -pl club-server spring-boot:test-run -Dspring-boot.run.main-class=example.variants.CatalogVariants -Dspring-boot.run.profiles=<version>`.
- A characterization test freezes, for each version, the tools as the model receives them, captured from the old catalog before the change.
- `tool-choice` drops the root `$schema` before fingerprinting.

## Alternatives Considered
- **Texts in properties (`description = "${…}"`)**: rejected, Spring AI 2.1.1 does not resolve placeholders in `description`.
- **Profiles on production classes (`@Profile("!variant")`)**: rejected, production code would name the measurement variants.
- **Keep `catalog.version` and add `@ConditionalOnProperty` on annotated classes in `src/main`**: rejected, the variants would still ship in the jar.
- **A separate `club-variants` module**: works, but one more module for seven small classes; a `test-jar` is the usual Maven way to share test code.
- **Keep `$schema` in the fingerprint**: rejected, every cassette would go stale without any change in what the model reads, and re-recording costs model calls.

## Consequences
- The production jar serves v1 only; variants need the test classpath.
- Parameter names in snake case (`ticket_number`) inside Java code: slide 3 shows `ticketNumber`, which would rename the property the model reads.
- The approved `tools/list` (R5) gains `title` and `$schema`.
- Adding a catalog variant means one class and one captured file.
