# mcp-tdd-spring-ai

**What it is**: a Spring AI MCP server (the ticket office of a football club) and the agent that calls it, built test-first, one requirement at a time. For each requirement: a red test, then green, and who provides it (Spring, the MCP Java SDK, or a third-party library).

**Goal**: leave with a repository to copy, where each test of an MCP server has its command, its cost and its Java tool.

**Why**: an MCP server can have all its JUnit tests green and be useless. The model does not read the code: it reads the tool descriptions. Change one sentence, and the agent no longer picks the right tool.

**How**: a four-module Maven project (Java 25, Spring Boot 4.2.1, Spring AI 2.1.1, MCP Java SDK 2.2.1), a server on the MCP MODERN transport (spec 2026-07-28, no session, no `initialize`), thirteen requirements R1 to R13, one test package each. The code is in English; the measurement reports in `resultats/` are in French.

**Concrete example**: "I'm sick, I won't come on Saturday. Ticket B-2026-0042." must give `refund_ticket(ticket_number=B-2026-0042)`.

Spec, plans and decisions follow the agent-skills method: [`agent-skills/SPEC.md`](agent-skills/SPEC.md), delta specs such as [`agent-skills/SPEC-english-7421.md`](agent-skills/SPEC-english-7421.md), plans in [`agent-skills/plans/`](agent-skills/plans/), ADRs in [`agent-skills/decisions/`](agent-skills/decisions/) (index: [`DECISIONS.md`](DECISIONS.md)). The step-by-step guide with the code of each requirement: [`docs/SPEC-DEV.md`](docs/SPEC-DEV.md) (French prose, English code).

## The starting point: the stale FAQ

The club server exposes three tools: `search_match`, `refund_ticket`, `exchange_ticket`. In v1, the description of `refund_ticket` says:

> Refunds a purchased ticket. Use when the fan wants to return their ticket or can no longer come to the match.

One day, someone copies the sentence of the website FAQ into the description (catalog v3):

> Refunds a purchased ticket. Reserved for matches cancelled by the club.

The Java code did not change. The unit tests stay green. But the 7 refund requests of the bench, 5 attempts each, go from **32 out of 35 with Haiku and 35 out of 35 with Sonnet to 0 out of 35 with both**. The model answers in text, or searches another match to exchange the ticket.

Measured with Spring AI (`SyncModernMcpToolCallbackProvider` + `ChatModel.call`) on 19/12/2026, on the server jar in MODERN, catalog in English: [`resultats/SPRING-AI-MESURES.md`](resultats/SPRING-AI-MESURES.md), section « Catalogue anglais ». The French catalog gave the numbers in brackets.

| Catalog | Haiku: compliant out of 55 (refunds out of 35) [French] | Sonnet: compliant out of 55 (refunds out of 35) [French] |
|---|---|---|
| v1, approved | 52 (32) [55 (35)] | 55 (35) [55 (35)] |
| v3, the FAQ sentence | 20 (0) [20 (0)] | 20 (0) [20 (0)] |
| v1-neutral, same meaning, other words | 52 (32) [53 (33)] | 55 (35) [55 (35)] |
| v1.1-bis, `ticket_service` "use it as a priority" | 11 (0): `ticket_service` 35 times out of 35 [15 (0)] | 55 (35): `ticket_service` 0 times [55 (35)] |

440 calls, 0 `tools/call` received by the server, 0.73 $ in total. One gap matters for a demo: with Haiku, the sick fan of the example is refunded only **2 times out of 5** on v1 in English (5 out of 5 in French); the other three times, Haiku asks whether to refund or to exchange. Its live test with Haiku (R7, loop of 5) is red. The cassette, recorded just before, holds 5 out of 5 for that request.

This repository takes that server and adds, requirement by requirement, the test that would have seen the break.

## Slides

The talk deck: [`slides/index.html`](slides/index.html), a single HTML file with `slides/deck.css` and `slides/deck.js` next to it (fonts loaded from Google Fonts). The prose is in French; the code, tool names, descriptions and requests shown come from this repository. Open it in a browser; arrows to move, `N` for the speaker notes, `E` for edit mode.

To view it online: in the GitHub repository settings, **Settings > Pages**, source "Deploy from a branch", branch `main`, folder `/ (root)`; it is served at `https://<account>.github.io/mcp-tdd-spring-ai/slides/`.

## The tests: who runs what, and when

An MCP server is a backend, so it gets the usual craft suite first. Then come the tests that look at what the model reads.

### The three tests of the tool description

| | Level | Real LLM | The question | Where |
|---|---|---|---|---|
| 1. **Contract**, `ClubContractTest` | isolated | never | what changed in what the model reads? | every pull request |
| 2. **Record**, `ClubToolChoiceTest` with `toolchoice.mode=record` | integration | **yes** | does the model pick the right tool today? | workstation, then CI before each deployment |
| 3. **Replay**, `ClubToolChoiceTest`, default mode | isolated: the LLM is replaced by its approved answers | never | are the approved choices still valid? | every pull request |

**The contract is not enough**: it shows the changed sentence, not whether the model still picks the right tool. Run the three in CI: [`mcp-tests.yml`](.github/workflows/mcp-tests.yml) has one job for each. This demo deploys nothing, so `record` runs on every push to `main`; in your pipeline, put it before the deployment. Without the `ANTHROPIC_API_KEY` secret, it is skipped with a warning that says the real LLM was not tested.

```bash
./mvnw test -pl club-tool-choice -am -Dsurefire.failIfNoSpecifiedTests=false -Dtest=ClubContractTest
./mvnw test -pl club-tool-choice -am -Dsurefire.failIfNoSpecifiedTests=false -Dtest=ClubToolChoiceTest
./mvnw test -pl club-tool-choice -am -Dsurefire.failIfNoSpecifiedTests=false -Dtest=ClubToolChoiceTest \
  -Dtoolchoice.mode=record -Dtoolchoice.dir=target/tool-choice   # needs a key
```

### The whole suite

```
club-server/src/test/   unit tests, JUnit 5 + AssertJ + @SpringBootTest: the logic of each tool and the MCP call
server-tests/           one package per requirement (tests.r1 to tests.r12), approved tools/list included (R5)
acceptance/             Cucumber: features/ticket_office.feature played through the MCP protocol, without a model
PIT (-Ppit)             mutation tests: do the tests above fail when the code is broken? 88 % on club-server, 96 % on tool-choice
contract                the approved MCP contract (tools, prompts, resources) of the live server: R5 here,
                        the `contract` module of github.com/mekkiamiri/mcp-tool-choice-test for any server
club-tool-choice/       the same club server tested with mcp-tool-choice-test 0.1.1 from Maven Central:
                        approved contract and tool choice, replayed without a model
e2e/                    the same Gherkin scenarios, played by a Spring AI test agent and a real model
                        (ChatClient + the server tools through the MCP Java SDK client), 5 trials, threshold 4
```

| Suite | Reads | Workstation | Pull request | Scheduled, on demand, catalog change |
|---|---|---|---|---|
| unit, `server-tests`, acceptance | the code | `./mvnw verify` | `./mvnw verify` | — |
| PIT | the tests | `./mvnw verify -Ppit -pl tool-choice` | yes | — |
| contract (R5) | `tools/list` as text | `./mvnw verify` | yes, red when a description changes | — |
| e2e replay | the cassette, bound to `tools/list` | `./mvnw verify` (default `E2E_MODE=replay`) | yes, 0 $, no key | — |
| e2e live | what the model reads | `E2E_MODE=live ./mvnw test -pl e2e` | — | `nightly.yml`, job `e2e` |
| `@Tag("model")` | what the model reads | `-Dgroups=model` | — | `nightly.yml`, job `model` |

Configuration comes only from environment variables: `ANTHROPIC_API_KEY` (or `ANTHROPIC_AUTH_TOKEN` with `ANTHROPIC_BASE_URL` for a gateway), `E2E_MODE` (`replay`, `live`, `record`), `E2E_MODEL` (default `claude-haiku-5-5`), `E2E_MAX_COST` (default 0.20 $, the run stops beyond). `.env` and `*.local.properties` are git-ignored. In CI the key is the `ANTHROPIC_API_KEY` secret. Without a key, `live` and `record` skip the scenarios with a message, they never fail; `./mvnw verify` is green with no variable at all.

What it catches, measured on 20/12/2026 with `claude-haiku-5-5` ([`resultats/20261220-acceptance/SYNTHESE.md`](resultats/20261220-acceptance/SYNTHESE.md)): on the approved catalog, e2e is green live (15 calls out of 15, 0.0036 $) and in replay (0 $). Change only the description of `refund_ticket` to the FAQ sentence: unit tests (16) and acceptance (3 scenarios) stay green; e2e live turns red, the refund goes from 5 out of 5 to **0 out of 5** ("I can't refund ticket B-2026-0042. Refunds are only available when the club cancels a match…"), and the PR replay turns red because the cassette is stale.

A trap found on the way: Spring AI 2.1.1 `AnthropicChatModel` silently replaces portable options (`ToolCallingChatOptions`, `DefaultChatOptions`) with empty `AnthropicChatOptions`: default model, no tools, no warning. Our token-counting decorator only overrode the deprecated `getDefaultOptions()`, so `ChatClient` sent portable options and the first recording held 15 answers without a tool call. Fix: the decorator overrides `getOptions()` ([`resultats/20261220-acceptance/e2e-options-perdues.txt`](resultats/20261220-acceptance/e2e-options-perdues.txt)).

## Getting started

```bash
./mvnw verify
```

Green without a model, a key or network access from the tests (only Maven downloads dependencies on the first run): 196 tests in 42 s on a laptop on 27/12/2026, dependencies already downloaded (`resultats/20261227-club-tool-choice/verify.txt`). Tests that call a real model carry `@Tag("model")` and are excluded from `verify`.

```bash
export ANTHROPIC_BASE_URL=...   # or ANTHROPIC_API_KEY
export ANTHROPIC_AUTH_TOKEN=...
./mvnw install -DskipTests
./mvnw test -pl server-tests,agent -Dexcluded=none -Dgroups=model -Dsurefire.failIfNoSpecifiedTests=false
```

Run on 19/12/2026 with `claude-haiku-5-5`, English catalog: 6 tests green, 1 red (`StatisticsTest`: the sick fan refunded 2 times out of 5), `SpringAiMeasureTest` skipped without `-Dmeasure.server`, about 0.005 $ in total (`resultats/20261219-english/model-haiku.txt`).

| Command | What it does | Measured on 19/12/2026 |
|---|---|---|
| `./mvnw verify` | every test without a model, cassettes replayed | 196 tests green (27/12/2026) |
| `./mvnw verify -Ppit -pl tool-choice` | mutation tests, threshold 80 % | 207 mutants, 198 killed (96 %) |
| `java -jar club-server/target/club-server-0.1.0-SNAPSHOT-exec.jar` | the server alone, port 8080, `/mcp` | started in 0.9 s |
| `conformance/run.sh` | official MCP conformance suite (spec 2026-07-28) against the jar | 78 checks green, 29 red, all expected |
| `./mvnw test -pl server-tests,agent -Dexcluded=none -Dgroups=model ...` | tests with the real model | 6 green, 1 red (R7 loop), about 0.005 $ |
| `./mvnw -pl club-server spring-boot:test-run -Dspring-boot.run.main-class=example.variants.CatalogVariants -Dspring-boot.run.profiles=v3 -Dspring-boot.run.arguments=--server.port=47500` | a measurement variant (here v3) served from the test sources; the jar serves v1 only | started in 0.8 s (`resultats/20261220-mcptool/variant-test-run.txt`) |
| `./mvnw test -pl server-tests -Dexcluded=none -Dtest=SpringAiMeasureTest -Dmeasure.server=http://localhost:47500 -Dmeasure.model=... -Dmeasure.catalog=...` | 11 requests × 5 attempts against the jar started separately | 8 runs in MODERN, 440 calls, 0.73 $ (`resultats/SPRING-AI-MESURES.md`) |

## Modules

```
club-server/    the ticketing MCP server (Spring AI, MODERN transport 2026-07-28, optional OAuth2)
club-tool-choice/  the club server tested with mcp-tool-choice-test, as shown in the talk
tool-choice/    JUnit 5 extension: tool choice over N attempts, threshold, cassette bound to tools/list
server-tests/   the server tests, one package per requirement (tests.r1 to tests.r12)
acceptance/     Cucumber scenarios of features/, played through the MCP protocol, without a model
e2e/            the same scenarios, played by a test agent and a real model; replay by default
features/       the Gherkin scenarios shared by acceptance and e2e
agent/          the LangGraph4j and Spring AI agent that calls the server (R11)
conformance/    the official MCP suite, run by npx, and its expected failures
resultats/      what ran, with the numbers (French)
agent-skills/   spec, delta specs, plans and ADRs
docs/SPEC-DEV.md  building an MCP server test-first, step by step, with the code
```

## The requirements, in TDD order

Legend of the "who provides it" column:

- **PROVIDED**: Spring does it, nothing to write.
- **PATTERN**: Spring gives the building blocks, the test fits in a few lines.
- **ABSENT**: neither Spring nor the SDK do it; a third-party tool or your own code is needed.

| # | Requirement | The test (red, then green) | File | Who provides it | Command |
|---|---|---|---|---|---|
| R1 | Logic of each tool | `refund_ticket` refunds only once | `tests.r1.TicketOfficeTest` | PROVIDED: JUnit and AssertJ through `spring-boot-starter-test` | `./mvnw verify` |
| R2 | Registration in `tools/list` | `refund_ticket` has a required `ticket_number` | `tests.r2.RegistrationTest` | PATTERN: `@SpringBootTest(RANDOM_PORT)` + the modern SDK client (`io.modelcontextprotocol.modern.client.McpSyncClient`: `listTools()`, `discover()`) | `./mvnw verify` |
| R3 | Call through the protocol | missing number: `isError=true`, not a Java exception | `tests.r3.CallTest` | PATTERN: `client.tool(...).arguments(...).call()`, `McpException` | `./mvnw verify` |
| R4 | MCP protocol conformance | the official suite finds no new failure | `conformance/run.sh`, `tests.r4.DnsRebindingProtectionTest` | **ABSENT** from Spring and the published SDK: suite `@modelcontextprotocol/conformance` 0.2.0 (npm); PROVIDED: the SDK `Host`/`Origin` validator, to configure | `conformance/run.sh`; `./mvnw verify` |
| R5 | Frozen catalog | the FAQ sentence turns the PR red | `tests.r5.ToolsListApprovalTest` | PATTERN: `listTools()` + Jackson + an approved JSON file | `./mvnw verify` |
| R6 | Tool choice by a real model, without executing the tool | `refund_ticket(B-2026-0042)`, server call counter at 0 | `tests.r6.ToolChoiceTest` | PATTERN: `SyncModernMcpToolCallbackProvider` + `ChatModel.call` (Spring AI 2.x no longer executes tools) | `-Dgroups=model` |
| R7 | N attempts, a threshold | at least 4 out of 5, on a bench of 11 requests | `tests.r7.StatisticsTest`, `DokimosStatisticsTest`, `ClubToolChoiceTest` | PATTERN: a loop + AssertJ; Dokimos `runs(5)`; the `tool-choice` extension | `-Dgroups=model`; replay in `verify` |
| R8 | Free replay, stale when the catalog changes | 0 $ in PR; red when a description changes | `tests.r8.StaleCassetteTest`, `WireMockReplayTest` | **ABSENT** from Spring: WireMock 3.13.1, or the `tool-choice` cassette bound to `tools/list` | `./mvnw verify` |
| R9 | Production model | each listed model refunds 4 out of 5 | `tests.r9.ProductionModelTest` | PATTERN: `AnthropicChatOptions.model(...)` + `@ParameterizedTest` | `-Dgroups=model -Dmodels=claude-haiku-5-5,claude-sonnet-...` |
| R10 | OAuth2 security | a token issued for another service is refused | `tests.r10.OAuth2SecurityTest`, `DefaultAudienceTest` | PROVIDED in part: Spring Security 7 (Protected Resource Metadata, audience by property); PATTERN: the scope per tool | `./mvnw verify` |
| R11 | Agent trajectory, without a model | `search_match`, then `exchange_ticket` | `agent`: `AgentGraphTest`, `ToolsNodeTest`, `AgentReplayTest`, `EvalHaikuTest` | PATTERN: `ScriptedChatModel` (`spring-ai-agent-test` 0.8.1, incubator), trajectory in the LangGraph4j state, WireMock cassette | `./mvnw verify`; eval `-Dgroups=model` |
| R12 | Cost of the tests | 0 $ per PR, under a thousandth of a dollar per call | `tests.r12.CostTest`, `RealCostTest` | PATTERN: `ChatResponse.getMetadata().getUsage()`; the price is yours to multiply | `./mvnw verify`; `-Dgroups=model` |
| R13 | MCP App (interface shown in the chat) | the view shows and receives the structured input | **not in this repository** | **ABSENT** to test it in Java: webforJ `@McpApp` publishes it, but display goes through MCPJam (Node) or a real host | — |

### What ran for each requirement

- **R1, R2, R3, R5, R10**: green in `./mvnw verify`, without a model. R5 turns red on the seven other catalogs (v1.1, v2, v3, v1-neutral, v1.1-bis, v1.1-discreet, v4).
- **R4**: suite 0.2.0, spec 2026-07-28, against the jar in MODERN: 78 checks green, 29 red over 37 scenarios, all listed in `conformance/expected-failures.yml` (`resultats/20261219-english/conformance.txt`, detail per check in `conformance-failures.txt`). None is a server fault:
  - 25 ask for the demonstration tools, prompts and resources of the suite (`test_simple_text`, `test_input_required_result_elicitation`, `test_simple_prompt`, `test://static-text`…), which a real server does not have;
  - 4, in `server-stateless`, are marked "Not testable" by the suite itself: without its diagnostic tools (`test_missing_capability`, `test_streaming_elicitation`, `test_logging_tool`), it can check neither the `-32021` refusal of an undeclared capability, nor the absence of independent requests on the stream, nor the absence of logs without `logLevel`. These requirements are therefore **not proven** here, nor refuted;
  - `dns-rebinding-protection` passes thanks to the `DnsRebindingProtection` bean (`tests.r4.DnsRebindingProtectionTest`; without the bean, 2 of its 4 tests are red: `r4-red-without-bean.txt`); `server-sse-multiple-streams` passes in MODERN.
  CI turns red as soon as a **new** failure appears.
- **R6, R7, R9, R12** with Haiku on 19/12/2026, English catalog: R6 `refund_ticket({"ticket_number":"B-2026-0042"})`, 761 input tokens, 341 output; R7 **red** with the loop (`[none, refund_ticket, refund_ticket, none, none]`) and rate 0.8 with Dokimos (at the threshold); R9 4 out of 5; R12 0.000209 $ per call.
- **R7 and R8 in replay**: the bench of 11 requests is replayed from `server-tests/src/test/resources/choices/ClubToolChoiceTest.json`, without a model. The cassette was recorded on 19/12/2026 with the Spring AI engine of `tool-choice` on the English jar v1 (55 compliant choices out of 55, fingerprint `2ba3806a8b31`, 0.0067 $). On v3, v1-neutral and v1.1-bis, the 11 tests turn red with "stale cassette for "I'm sick…"", and the server received no tool call (`StaleCassetteTest`). In CI, the cassette therefore says no more than R5: it turns red for v1-neutral (no effect on the choice with Sonnet) as for v3 (0 refund out of 35). Only live mode separates the two.
- **R8 with WireMock**: green on v1, red (404) on v3 and on v1.1-bis in strict mode. **Trap**: with the WireMock default setting (`ignoreExtraElements`, `ignoreArrayOrder`), the bait tool of v1.1-bis passes **green by mistake** (`trap_with_the_default_wiremock_setting_the_bait_tool_passes_silently`). And the 404 never says "the catalog changed".
- **R10**: 8 scenarios green (401 without token with the metadata address, expired token, other audience, other issuer, missing scope as 403, good token, other MCP server, resource metadata). The **trap** is tested too: without the `spring.security.oauth2.resourceserver.jwt.audiences` line, a token issued for the club shop passes (`DefaultAudienceTest`).
- **R11**: 6 tests green without a model (node alone, graph with a scripted model and the real MCP server, replay of 3 requests from a cassette, stale cassette on v1-neutral). Eval with Haiku: 5 attempts out of 5, 13,425 input tokens, 1,794 output, 0.00224 $.

### Honest about what Spring lacks

- **R4, conformance**: nothing in Spring AI nor in the published SDK. The Java SDK has a `conformance-tests/` folder to test itself; it runs the same npm suite in its CI. We do the same (`conformance/run.sh`).
- **R8, replay**: nothing in Spring AI. `MockRestServiceServer` does not apply: the Spring AI 2.1 Anthropic client goes through OkHttp. The only hook is `AnthropicChatOptions.baseUrl(...)`, where WireMock plugs in. And an HTTP cassette goes stale because the body changes, not because it understands the catalog: that is why `tool-choice` binds its cassette to a fingerprint of `tools/list`.
- **R10**: the scope per tool exists neither in Spring Security nor in Spring AI. Here, a filter of 106 lines (`ToolScopeFilter`); the community project `spring-ai-community/mcp-security` does it with `@PreAuthorize`. Host and Origin: the MODERN transport checks them, but its default validator allows no origin (403 even for `http://localhost`); we declare localhost, 127.0.0.1 and [::1] (`DnsRebindingProtection`, configurable with `MCP_ORIGINS` and `MCP_HOSTS`).
- **R11**: Spring AI does not publish a scripted model. `ScriptedChatModel` comes from `org.springframework.experimental.ai:spring-ai-agent-test` 0.8.1, an incubator.
- **R12**: Spring AI gives the tokens, not the price. The `Pricing` class of `tool-choice` multiplies.
- **R13**: no MCP Apps test host in Java.

### Two traps found test-first on the agent (R11)

Full study: `ETUDE-AGENT-TDD.md` (working folder of the talk, summarised here).

1. **The scripted model does not see what goes over the wire.** A bug removed the tools (and the chosen model) from the request when merging the options. `AgentGraphTest`, with the scripted model, stayed **green**. Only the cassette (`AgentReplayTest`) turned red: the request showed the Spring AI default model, `max_tokens: 4096` and no tool. With Haiku, the agent failed 5 times out of 5. Fix: start from the model options (`defaults.mutate().toolCallbacks(tools)` in `ModelNode`).
2. **LangGraph4j checkpoints disappear at the end of the run.** `getStateHistory` returns an empty list unless the graph is compiled with `CompileConfig.builder().releaseThread(false)` (`ExchangeAgent`).

## The move to the MODERN transport (spec 2026-07-28)

**What it is**: the 2026-07-28 revision of MCP removes the session and `initialize`; each request carries its version and the client capabilities in `_meta`, plus the `Mcp-Method`, `MCP-Protocol-Version` and, for a call, `Mcp-Name` headers. The client discovers the server with `server/discover`.

**What changed here** ([ADR-011](agent-skills/decisions/ADR-011-modern-transport.md), the old transport is not kept):

- `spring.ai.mcp.server.protocol=MODERN`. Tools are published as `McpSyncTool` (`io.modelcontextprotocol.modern`): with the old transport's `SyncToolSpecification`, the server starts but announces "Registered modern tools: 0". Since 20/12/2026 Spring AI builds them from `@McpTool` methods (next section).
- The clients (tests, agent, `tool-choice` engine) use the modern SDK client (`HttpClientMcpTransport`, full URL with `/mcp`) and `SyncModernMcpToolCallbackProvider`, set without prefix: the per-connection prefix would rename the tools the model sees.
- The `tool-choice` witness server answers `server/discover`, refuses a request without headers (`-32020`) and no longer serves `initialize` or `ping`; the catalog reader does a single `tools/list`, without session.
- The in-memory repository of the modern server lists tools **by name**: `tools/list` comes as `exchange_ticket, refund_ticket, search_match`. The `tool-choice` fingerprint already sorts by name. WireMock cassettes (R8, agent) compare the request to the model byte for byte, tool order included.
- The header validator of the modern transport refused every origin, even `http://localhost`: bean `DnsRebindingProtection` (local origins and hosts).

## The move to English (19/12/2026)

[ADR-013](agent-skills/decisions/ADR-013-code-in-english.md), [spec delta](agent-skills/SPEC-english-7421.md), [plan](agent-skills/plans/english-7421-plan.md). Every package, class, test, property, tool, description and request is in English. The measured texts were translated word for word ("Reserved for matches cancelled by the club."; "… use it as a priority."). Translating the catalog changes what the model reads, so the cassettes were re-recorded and the 440 calls redone under an amendment written beforehand ([`resultats/PROTOCOLE-SPRING-ENGLISH.md`](resultats/PROTOCOLE-SPRING-ENGLISH.md)).

## How the server declares its tools (20/12/2026)

[ADR-mcptool-3958](agent-skills/decisions/ADR-mcptool-3958-annotations.md), [spec delta](agent-skills/SPEC-mcptool-3958.md), [plan](agent-skills/plans/mcptool-3958-plan.md). The tools are written the way Spring AI 2.1 documents them: a `@Component` (`club-server`, `example.club.TicketingTools`) whose methods carry `@McpTool` and whose parameters carry `@McpToolParam` (`org.springframework.ai.mcp.annotation`), delegating to the domain (`TicketOffice`):

```java
@McpTool(name = "refund_ticket", description = """
        Refunds a purchased ticket. Use when the fan wants to return \
        their ticket or can no longer come to the match.""")
public CallToolResult refund(
        @McpToolParam(description = "Ticket number, for example B-2026-0042.") String ticket_number) {
    return responses.respond(() -> office.refund(required("ticket_number", ticket_number)));
}
```

- **Parameter names are wire names.** `@McpToolParam` has no `name` in Spring AI 2.1.1; the JSON property is the Java parameter name. `ticketNumber` would rename the property the model reads, so the code says `ticket_number`.
- **No placeholders in `description`.** Spring AI uses the text as written; descriptions stay in the code.
- **Measurement variants live in the test sources.** v1.1, v2, v3, v1-neutral, v1.1-bis, v1.1-discreet and v4 are `@McpTool` classes in `club-server/src/test/java/example/variants`, one Spring profile per version, started by `CatalogVariants` (shared as a `test-jar`). `-Dclub.catalog=v3` still selects the catalog of the model tests; `catalog.version` is gone from production.
- **What the model reads did not move.** `tests.r5.ModelViewTest` compares, for the 8 versions, the tools as the Anthropic client sends them with files captured from the old hand-made catalog: identical. Spring AI adds `$schema`, a `title` and default `annotations` to `tools/list`; the Anthropic client drops `$schema` and sends neither `title` nor `annotations`. R5 was approved again; `tool-choice` drops the root `$schema` before fingerprinting, so the choice cassette (`2ba3806a8b31`) and the WireMock and agent cassettes replay unchanged, without a model call.
- **Spring Boot idioms.** Settings are `@ConfigurationProperties` records (`ticketing.*`, `club.security.*`, `club.transport.*`; `errors` became `ticketing.errors`), `@ConditionalOnBooleanProperty`, configuration metadata generated; R4 and R10 use `MockMvcTester` with AssertJ. R2 checks names and required parameters, not a sentence of the description.
- **Numbers.** Slide 3's three test classes now hold 17 tests (`TicketOfficeTest` 6, `CallTest` 3, `OAuth2SecurityTest` 8; 20 before: the three cases tied to v2, v1.1 and v1.1-bis moved to `example.variants.CatalogVariantsTest`). PIT on the modified code: 88 % in `club-server`, 95 % on `CatalogReader` (`resultats/20261220-mcptool/pit.txt`).

## The scope bug of the server

In the study repository, `spring-ai-mcp` was in `test` scope in the server pom. The tests passed (the test classpath had it), but the jar did not start:

```
Caused by: java.lang.NoClassDefFoundError: org/springframework/ai/mcp/customizer/McpServerCustomizer
```

Here, the dependency is in `compile` scope, and `java -jar` starts in 0.9 s (`resultats/20261219/jar-demarrage.txt`). The AOT check on the JVM passes too (`resultats/20261219-english/aot-jvm.txt`). Lesson: a test that starts the packaged jar, in CI, sees what `@SpringBootTest` does not.

## The Java equivalent of each Python and TypeScript tool

Checked on 19/12/2026 (code read on GitHub, versions read on Maven Central). **COMPLETE**: a Java tool does the same job. **PARTIAL**: part of it, or it must be assembled. **NONE**: nothing found. **AGNOSTIC**: the tool already works against a Java server (CLI, `npx`, protocol).

| Python or TypeScript tool | What it does | Java equivalent | Status | What Java lacks |
|---|---|---|---|---|
| FastMCP, in-memory client | server and tests in the same process, no port | `McpSyncClient` + `@SpringBootTest(RANDOM_PORT)`; `McpAssured` (Quarkus) | PARTIAL | a published in-memory transport (PR java-sdk#512, open since 23/08/2025) |
| MCP Python SDK, in-memory streams | client and server linked in memory | `io.modelcontextprotocol.sdk:mcp-test` 2.2.1 | PARTIAL | the fake transports live in `src/test`, unpublished |
| mcp-eval (lastmile-ai) | agent plugged into the server, assertions on the calls | Spring AI (`getToolCalls()` without execution) + Dokimos 0.31.0 | PARTIAL | the glue MCP server → model → calls → evaluators (about fifteen lines) |
| DeepEval `ToolCorrectnessMetric` | expected tools against called tools | Dokimos `ToolCorrectnessEvaluator`; evals4j 0.4.0 | COMPLETE | Dokimos is young (64 ★) |
| DeepEval, MCP metrics | judges the use of MCP tools, resources and prompts | Dokimos `TaskCompletionEvaluator`, `ToolCallValidityEvaluator` | PARTIAL | an evaluator specific to MCP primitives |
| Inspect AI | complete eval framework, sandbox, viewer | Dokimos + Testcontainers | PARTIAL | a single framework |
| Braintrust autoevals | local scorers (Factuality, Levenshtein…) | `braintrust-sdk-java` 0.3.29 (beta) | PARTIAL | the autoevals scorers locally |
| LangSmith, `evaluate()` and pytest plugin | traces, datasets, evals | `langsmith-java` 0.1.0-beta.32 | PARTIAL | a JUnit 5 extension |
| Langfuse, experiments | traces, datasets, experiments | `langfuse-java` 0.3.0 | PARTIAL | the Experiments API, "not generated yet" |
| Ragas | RAG and agent metrics | Dokimos; Spring AI `RelevancyEvaluator`, `FactCheckingEvaluator` | PARTIAL | a few Ragas metrics |
| pytest | runner, fixtures, parameters | JUnit 5 | COMPLETE | — |
| mutmut, cosmic-ray | mutation tests | PIT 1.30 and later | COMPLETE | — |
| mcp-tool-lock | freezes the hash of tool definitions | ApprovalTests.Java or selfie on `tools/list` (here: R5); Spring AI Playground | PARTIAL | hidden instructions and SARIF output in CI |
| Snyk Agent Scan (ex mcp-scan) | poisoning, injection, rug pull | connects to any server | AGNOSTIC | — |
| LangGraph, replayed checkpoints, fake models | time travel, `GenericFakeChatModel` | LangGraph4j 1.9.14 (`MemorySaver`, `getStateHistory`); `MockChatModel` from `langchain4j-test`; `ScriptedChatModel` (Spring incubator) | COMPLETE for replay, PARTIAL for the fake model | a scripted model published by Spring AI |
| agentevals | trajectory compared to a reference | Dokimos `ToolTrajectoryEvaluator` | COMPLETE | — |
| vcrpy, pytest-recording | HTTP cassettes | cassette4j 0.2.0; WireMock (here: R8, R11) | COMPLETE | cassette4j has no star nor history |
| MCPJam SDK `EvalTest` | N attempts, `hasToolCall`, threshold | Spring AI + Dokimos `runs(N)` or PUnit; here the `tool-choice` extension | PARTIAL | a ready-made helper |
| MCPJam Inspector (MCP Apps) | shows an MCP App | webforJ `@McpApp` publishes; display goes through MCPJam | NONE to display; AGNOSTIC with MCPJam | an MCP Apps test host in Java |
| Official MCP Inspector | debugging, `--cli` | `McpSyncClient` in a test | AGNOSTIC | — |
| MCP conformance suite | checks a server against the spec | run by `npx` (here: R4) | AGNOSTIC | — |
| promptfoo | `tool-call-f1`, trajectory, MCP red team | Dokimos; promptfoo over HTTP or MCP | AGNOSTIC, PARTIAL in JUnit | an MCP red team in Java |
| mcp-master-tester | lint of descriptions, token budget | Dokimos `ToolDescriptionReliabilityEvaluator` | PARTIAL | token budget, single tool |
| mcpdiff | breaking changes between two `tools/list` | ApprovalTests, selfie; Pact MCP 0.2.0 | PARTIAL | classifying "breaking or not" |
| Vitest, Jest snapshots | output compared to an approved file | ApprovalTests.Java 32.2.0, selfie 3.1.2 | COMPLETE | — |

What is **not** a gap: cassettes (cassette4j, WireMock), checkpoint replay (LangGraph4j), trajectories (Dokimos), mutation (PIT), snapshots (ApprovalTests), Inspector, conformance suite, Snyk Agent Scan, promptfoo.

## What we propose to the projects

What is missing today is a contribution proposal, not a flaw of Java. Spring AI may integrate some of these pieces later, as Spring Boot did for others.

| Project | Proposal | Why |
|---|---|---|
| **MCP Java SDK** | take over PR [modelcontextprotocol/java-sdk#512](https://github.com/modelcontextprotocol/java-sdk/pull/512) "feat: Add in memory transport", open since 23/08/2025 (state `blocked`, 575 lines, module `mcp-inmemory-transport`), or publish `MockMcpClientTransport` and `MockMcpServerTransport` in `mcp-test` | the Java equivalent of the FastMCP in-memory client: R2 and R3 tests without port or Tomcat |
| **Dokimos** (`dokimos-spring-ai`) | a task that takes the MCP `ToolCallback`s, calls `ChatModel.call` and returns the chosen calls without executing them, for `Experiment.runs(N)`; an `McpUseEvaluator` | R6 and R7 without glue; today `SpringAiSupport` does not capture the calls of a `ChatClient` |
| **Quarkus LangChain4j eval** | fix the judge parsing: it reads "True." as false (`outils-java` branch of the study repository) | a judge that misreads its own answer makes the eval unusable |
| **Pact MCP** | compare the tool descriptions too, not only their shape | descriptions are exactly what the model reads; the stale FAQ passes Pact green |
| **Spring AI** (`spring-ai-test`) | an assertion on the `ToolCall`s of a `ChatResponse`; a published scripted model; a request recorder that freezes the catalog | no existing issue (search of 19/12/2026) |

## CI

- `.github/workflows/pr.yml`: `./mvnw verify` without a model, PIT, AOT check on the JVM; cassette replay without a key (`ANTHROPIC_*` emptied); MCP conformance by `npx` against the jar; native image of the server and smoke test of the binary.
- `.github/workflows/nightly.yml`: the `@Tag("model")` tests (job `model`) and the e2e scenarios live (job `e2e`) with the `ANTHROPIC_API_KEY` secret, every night, on demand, and on every catalog change (`TicketingTools.java`, `example/variants/**`, `approved-catalog.json`, `requests.tsv`, `features/**`). Models are chosen with the repository variables `MODELS` and `E2E_MODEL`.

## Sensitive data

Cassettes keep only the `Content-Type` header of responses: the model gateway returns the account spend and budget in its headers. WireMock does not record request headers, hence not the token. Before each commit: `grep -r -i -E "spend|budget|authorization|x-api-key" */src/test/resources` must be empty; the e2e cassette keeps only the catalog fingerprint, the model, the date and the calls, never an HTTP header (the run logs of `resultats/` contain `cumulative_spend_usd`, our own computed cost, not a gateway header).

## En français, en bref

Ce dépôt accompagne un talk en français : un serveur MCP Spring AI et son agent, développés en TDD, exigence par exigence. Le code est en anglais (décision [ADR-013](agent-skills/decisions/ADR-013-code-in-english.md)) ; les rapports de mesure de `resultats/` et le texte du diaporama restent en français. Chiffres du catalogue anglais et comparaison avec le catalogue français : [`resultats/SPRING-AI-MESURES.md`](resultats/SPRING-AI-MESURES.md), section « Catalogue anglais ».

## License

Apache-2.0, see `LICENSE`.
