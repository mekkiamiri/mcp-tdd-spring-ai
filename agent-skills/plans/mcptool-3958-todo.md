# Tasks: tools declared with `@McpTool` (spec 3958)

Plan: [`mcptool-3958-plan.md`](mcptool-3958-plan.md).

- [x] **T1 Spec delta, ADR, plan**
  - Verify: relative links resolve.
- [x] **T2 Characterization of the 8 catalogs**
  - Acceptance: `server-tests/src/test/resources/model-view/<version>.json`, test `tests.r5.ModelViewTest`, green on the old catalog.
  - Verify: `./mvnw verify -pl club-server,tool-choice,server-tests -Dtest=ModelViewTest -Dsurefire.failIfNoSpecifiedTests=false`.
- [x] **T3 R2 reads structure, not sentences**
  - Acceptance: `RegistrationTest` checks names and required parameters only.
- [x] **T4 Fingerprint without `$schema`**
  - Acceptance: red test in `CatalogReaderTest`, then green; cassette fingerprint `2ba3806a8b31` unchanged.
- [x] **T5 Switch to `@McpTool`, variants in test sources**
  - Acceptance: `TicketingTools`, `ToolResponses`; variants in `club-server/src/test/java/example/variants`; old catalog classes removed; R5 approved again; T2 test green.
  - Verify: `./mvnw clean verify` green.
- [x] **T6 `@ConfigurationProperties` records**
  - Acceptance: no `@Value` in `club-server/src/main`; `@ConditionalOnBooleanProperty`.
- [x] **T7 `MockMvcTester` in R4 and R10**
- [x] **T8 Evidence and docs**
  - Acceptance: `resultats/20261220-mcptool/` (verify, AOT, PIT, replays, slide 3 count, Haiku check); README and `docs/SPEC-DEV.md` updated.
  - Result: 188 tests green; PIT 88 % (club-server, modified classes), 95 % (CatalogReader); Haiku check not run, no model credentials in the session (`IMPOSSIBLE.md`).
