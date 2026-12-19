# Tasks: code in English (spec 7421)

Plan: [`english-7421-plan.md`](english-7421-plan.md). The translation tasks touch more than 5 files each: a rename cannot be split per file without leaving the build broken between commits.

- [x] **T1 Spec, plan, SPEC.md and ADRs**
  - Acceptance: `agent-skills/SPEC-english-7421.md`, `SPEC.md`, `decisions/ADR-001` to `ADR-013`, links from the README work.
  - Verify: every relative link in `agent-skills/` and README resolves to a file.
- [x] **T2 Amendment to the protocol, committed before any model call**
  - Acceptance: `resultats/PROTOCOLE-SPRING-ENGLISH.md`, prediction "same trends", criteria written.
  - Verify: its commit is older than the first file of `resultats/20261219-english/`.
- [x] **T3 `choix-outil` becomes `tool-choice` (refactor, green)**
  - Acceptance: packages `io.github.mekkiamiri.toolchoice.*`, English API (`calls`, `withArgument`, `atLeast`, `outOf`), `toolchoice.*` parameters, cassette converted to English keys with the same fingerprint.
  - Verify: `./mvnw clean verify` green, 180 tests; `./mvnw verify -Ppit -pl tool-choice` at least 80 %.
- [x] **T4 Tests of `club-server`, `server-tests` and `agent` in English (red)**
  - Acceptance: English packages, classes, test names and expected texts; `requests.tsv` in English.
  - Verify: `./mvnw clean verify` fails because the production names and texts do not exist yet.
- [x] **T5 Production code and resources in English (green)**
  - Acceptance: `club-server`, `agent`, properties, approved catalog; no French domain word in `*/src`.
  - Verify: `./mvnw clean verify` green except the three cassette replays, which go stale until T6.
- [x] **T6 Cassettes re-recorded on the English catalog**
  - Acceptance: choice cassette (C1, Haiku, jar v1), WireMock R8 cassette, agent cassette; headers reduced to `Content-Type`.
  - Verify: replay green without a key; v3, v1-neutral, v1.1-bis stale.
- [x] **T7 CI, conformance, docs, evidence**
  - Acceptance: `pr.yml`, `nightly.yml`, `conformance/`, devcontainer, README in English, CONTRIBUTING, CLAUDE.md; `resultats/20261219-english/verify.txt`, `pit-tool-choice.txt`, `aot-jvm.txt`, `conformance.txt`.
  - Verify: `./mvnw clean verify`, PIT, AOT check, `conformance/run.sh` with the same expected failures.
- [x] **T8 440 calls on the English catalog**
  - Acceptance: 8 runs, 0 `tools/call`, replays C2 to C5, section "Français contre anglais" in `SPRING-AI-MESURES.md`.
  - Verify: each number in the section is read from a file of `resultats/20261219-english/`.
- [x] **T9 Slides**
  - Acceptance: English code, names, descriptions, requests; English numbers; slide 9 wording kept honest.
  - Verify: `verif.py`: at most 40 visible words per slide, continuous markers, 40 to 43 min.
- [x] **T10 Slides copied to `slides/index.html`**
  - Verify: relative paths of `deck.css` and `deck.js` resolve.

## Checkpoint after T3
- [x] verify green, PIT at least 80 % (180 green, 96 %)

## Checkpoint after T6
- [x] verify green, French word search empty, replay without a key green

## Checkpoint after T10
- [x] every success criterion of the spec met except E1 and E3 (Haiku, sick fan); report to the author
