# Spec Delta: the same Gherkin scenarios, played by the MCP protocol and by a real model

Status: implemented, to be reviewed by the author

Original spec: [`SPEC.md`](SPEC.md). Decision: [`ADR-acceptance-7421`](decisions/ADR-acceptance-7421-two-levels.md). Plan: [`plans/acceptance-7421-plan.md`](plans/acceptance-7421-plan.md).

## Objective

The talk opens on a full craft test suite for the club server: JUnit unit tests, mutation tests (PIT), acceptance tests. A crafter in the room must not be able to say "your tests were weak". Then the description of `refund_ticket` changes, the Java code does not, and every one of those tests stays green, while an end-to-end test where a real model reads the fan's words turns red.

So the repository needs the two missing levels of the pyramid, written once in Gherkin:

- **acceptance**: three scenarios (refund a purchased ticket, exchange a ticket, an unknown ticket is refused), played through the MCP protocol by the MCP Java SDK client against the server started by `@SpringBootTest`, without a model;
- **e2e**: the same three scenarios, where a real model receives the fan's sentence with the tools of the server, N attempts and a threshold; replayed from a cassette in a pull request, live at night and when the catalog changes.

## Current Behavior

- Unit tests: `server-tests` `tests.r1.TicketOfficeTest`, `club-server` `example.club.*Test`. Protocol tests: `tests.r2`, `tests.r3`. Contract: `tests.r5.ToolsListApprovalTest`. Tool choice by a model: `tests.r6` to `tests.r9`, `tool-choice`. PIT: 88 % on the modified `club-server` code.
- No Gherkin, no test that plays a fan's request end to end: the model chooses, the server executes, the ticket changes.

## New Behavior

1. `features/ticket_office.feature` at the root: three scenarios, in English. Each `When` step states the intent (`asks to refund ticket B-2026-0042`) and carries the fan's own words in a doc string. Each `Then` checks the tool called with its arguments, then the effect on the ticket.
2. Module `acceptance`: Cucumber (`cucumber-junit-platform-engine`, `cucumber-spring` 8.1.0) run by the JUnit Platform suite engine in `./mvnw verify`. The glue reads the intent, calls the tool with `McpSyncClient` (MCP Java SDK, modern client) on the server started by `@SpringBootTest(RANDOM_PORT)`, and reads the ticket state. The doc string is not read.
3. Module `e2e`: the same feature file, another glue. The `When` step reads only the doc string, sends it to a model with the tools of the server (`tool-choice` `AnthropicFactory`, `ChatModel` with the MCP tools, execution disabled), 5 attempts; each chosen call is then executed on the real server through the MCP client, and the ticket state is read after it. `Then` passes at 4 out of 5. Mode `-Dtoolchoice.mode`: `replay` by default (cassette bound to the `tools/list` fingerprint, no key), `live`, `record`.
4. Tickets are set up through the `TicketOffice` bean (`Given`), read through a test helper of the `club-server` test-jar (`example.club.domain.TicketStates`). Production code does not change.

## Success Criteria

- `./mvnw clean verify` green without a key, acceptance and e2e (replay) included.
- On a temporary copy where only the description of `refund_ticket` changes to the FAQ sentence: acceptance green, e2e replay red ("stale cassette"), e2e live with Haiku red on the refund scenario. On the original catalog: e2e live green. Runs and cost written in `resultats/20261220-acceptance/`.
- PIT on `club-server` with the command of `resultats/20261220-mcptool/pit.txt`: at least 88 %.

What must NOT change: `club-server/src/main`, the tool descriptions, the existing cassettes and approved files, the versions of Java, Spring Boot, Spring AI and the MCP SDK.

## Boundaries

- Never: a model call in `./mvnw verify`; the e2e cassette re-recorded by CI.
- Ask first: any change to a tool description.

## Out of Scope (Deferred)

- The agent (`agent` module) playing the scenarios: it has its own trajectory tests (R11).
- A Gherkin report published by CI.
