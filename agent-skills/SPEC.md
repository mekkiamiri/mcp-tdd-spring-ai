# Spec: mcp-tdd-spring-ai, an MCP server and its agent built test-first — V2

V1 described the repository with French code. V2 folds in the delta [`SPEC-english-7421.md`](SPEC-english-7421.md): code, tools, descriptions and requests in English. The step-by-step guide with the code of each step stays in [`docs/SPEC-DEV.md`](../docs/SPEC-DEV.md) (French prose, English code). Decisions: [`decisions/`](decisions/).

## Objective

**What it is**: a Spring AI MCP server (the ticket office of a football club) and the agent that calls it, developed test-first, one requirement at a time.

**Who it is for**: Spring developers who ship an MCP server and want, for each kind of test, the command, the cost and the Java tool that does it.

**Why**: an MCP server has two clients. Java code calls the tools; the model reads their descriptions. Usual JUnit tests cover only the first. Changing one sentence of a description can leave every unit test green while the agent stops choosing the right tool (measured: refunds from 35/35 to 0/35).

**Success**: every requirement R1 to R13 has a test that went red, then green, in its own package, and the README says who provides it (Spring, the MCP Java SDK, or a third-party library) with the proof.

## Tech Stack

Java 25 (GraalVM), Spring Boot 4.2.1, Spring AI 2.1.1, MCP Java SDK 2.2.1 on the MODERN transport (spec 2026-07-28, no session, no `initialize`), Spring Security 7, LangGraph4j 1.9.14, `spring-ai-agent-test` 0.8.1 (incubator), WireMock 3.13.1, Dokimos 0.31.0, PIT 1.30.0, MCP conformance suite 0.2.0 (npm).

## Commands

```bash
./mvnw clean verify                                   # every test without a model, cassettes replayed
./mvnw verify -Ppit -pl tool-choice                   # mutation tests, threshold 80 %
./mvnw -Pnative package -DskipTests -pl club-server && java -Dspring.aot.enabled=true -jar club-server/target/club-server-0.1.0-SNAPSHOT-exec.jar
conformance/run.sh                                    # official MCP conformance suite against the jar
./mvnw install -DskipTests && ./mvnw test -pl server-tests,agent -Dexcluded=none -Dgroups=model -Dsurefire.failIfNoSpecifiedTests=false
./mvnw test -pl server-tests -Dexcluded=none -Dtest=SpringAiMeasureTest -Dmeasure.server=http://localhost:47500 -Dmeasure.model=claude-haiku-5-5 -Dmeasure.catalog=v1
```

## Project Structure

```
club-server/    the MCP ticketing server (Spring AI, MODERN transport, optional OAuth2)
tool-choice/    JUnit 5 extension: tool choice over N attempts, threshold, cassette bound to tools/list
server-tests/   server tests, one package per requirement (tests.r1 to tests.r12)
agent/          the LangGraph4j + Spring AI agent that calls the server (R11)
conformance/    official MCP suite run by npx, and its expected failures
resultats/      what ran, with the numbers (French)
agent-skills/   spec, delta specs, plans, ADRs
slides/         the talk deck (French prose, English code)
```

## Code Style

No comment, no Javadoc: the test name carries the intent. English identifiers. `LinkedHashMap` for anything that goes into `tools/list`.

```java
@Test
void refunding_a_purchased_ticket_refunds_it_only_once() {
    TicketOffice office = new TicketOffice();
    office.buy(TICKET);
    ToolService tools = new ToolService(CatalogVersion.V1, office);

    assertThat(tools.call("refund_ticket", Map.of("ticket_number", TICKET)))
            .isEqualTo(new ToolReply(false, "Ticket B-2026-0042 refunded."));
}
```

## Testing Strategy

- `./mvnw verify` stays green without a model or key. Tests that call a real model carry `@Tag("model")` and run at night (`nightly.yml`).
- One test package per requirement in `server-tests` (`tests.rN`); the red test comes first.
- Cassettes are read before commit: response headers reduced to `Content-Type`.
- `tool-choice` keeps a mutation score of at least 80 %.

## Requirements (R1 to R13)

| # | Requirement | Test (red, then green) | Acceptance | Who provides it |
|---|---|---|---|---|
| R1 | Logic of each tool | `tests.r1.TicketOfficeTest` | `refund_ticket` refunds once, then refuses | PROVIDED: JUnit, AssertJ |
| R2 | Registration in `tools/list` | `tests.r2.RegistrationTest` | `refund_ticket` has required `ticket_number`; `server/discover` announces 2026-07-28 | PATTERN: `@SpringBootTest(RANDOM_PORT)` + modern SDK client |
| R3 | Call through the protocol | `tests.r3.CallTest` | missing number gives `isError=true`, not a Java exception | PATTERN: `client.tool(...).call()` |
| R4 | Protocol conformance | `conformance/run.sh`, `tests.r4.DnsRebindingProtectionTest` | no new failure in the official suite; foreign Origin or Host refused | ABSENT from Spring: npm suite; SDK header validator |
| R5 | Frozen catalog | `tests.r5.ToolsListApprovalTest` | the FAQ sentence turns the PR red | PATTERN: `listTools()` + approved JSON |
| R6 | Tool choice by a real model, tool not executed | `tests.r6.ToolChoiceTest` | `refund_ticket(B-2026-0042)`, server call counter at 0 | PATTERN: `SyncModernMcpToolCallbackProvider` + `ChatModel.call` |
| R7 | N attempts, a threshold | `tests.r7.StatisticsTest`, `DokimosStatisticsTest`, `ClubToolChoiceTest` | at least 4 out of 5 on 11 requests | PATTERN: loop; Dokimos `runs(5)`; `tool-choice` extension |
| R8 | Free replay, stale when the catalog changes | `tests.r8.StaleCassetteTest`, `WireMockReplayTest` | 0 $ in PR; red when a description changes | ABSENT from Spring: WireMock, or the `tool-choice` cassette bound to `tools/list` |
| R9 | Production model | `tests.r9.ProductionModelTest` | each listed model refunds 4 out of 5 | PATTERN: `AnthropicChatOptions.model(...)` + `@ParameterizedTest` |
| R10 | OAuth2 security | `tests.r10.OAuth2SecurityTest`, `DefaultAudienceTest` | a token issued for another service is refused | PROVIDED in part: Spring Security 7; PATTERN: scope per tool |
| R11 | Agent trajectory, without a model | `agent`: `AgentGraphTest`, `ToolsNodeTest`, `AgentReplayTest`, `EvalHaikuTest` | `search_match`, then `exchange_ticket` | PATTERN: `ScriptedChatModel`, LangGraph4j state, WireMock cassette |
| R12 | Cost of the tests | `tests.r12.CostTest`, `RealCostTest` | 0 $ per PR, under a thousandth of a dollar per call | PATTERN: `getUsage()` × price |
| R13 | MCP App | not in this repository | the view shows and receives structured input | ABSENT: no MCP Apps test host in Java ([`IMPOSSIBLE.md`](../IMPOSSIBLE.md)) |

## Boundaries

- Always: red test first; `./mvnw verify` green without a key before a commit; cassettes cleaned; numbers only from files produced by a protocol written beforehand.
- Ask first: changing a tool description (it changes what the model reads: re-record and re-measure), adding a dependency, changing CI.
- Never: commit a secret or a spend header, build a native image on the workstation, delete a red test to get green.

## Success Criteria

`./mvnw clean verify` green without a key; PIT of `tool-choice` at least 80 %; AOT check on the JVM passes; conformance has no new failure; replays green on v1 and "stale" on every other catalog; every number in README and slides traced to a file in `resultats/`.

## Out of Scope (Deferred)

- R13 tested in Java: no MCP Apps test host exists in Java.
- Native image on the workstation: CI only (`pr.yml`, job `native`).
- An in-memory MCP transport: proposed upstream (java-sdk PR #512), not built here.
