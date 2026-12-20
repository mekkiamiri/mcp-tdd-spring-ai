# Implementation Plan: acceptance and e2e scenarios

Source spec: [`../SPEC-acceptance-7421.md`](../SPEC-acceptance-7421.md)

## Tasks, in order

- [x] T1 Spec delta, ADR, plan.
- [x] T2 Red: `features/ticket_office.feature`, module `acceptance` (pom, suite, Spring context), glue absent. Verify: the three scenarios fail as undefined.
- [x] T3 Green acceptance: glue with `McpSyncClient`, `TicketStates` helper in the `club-server` test-jar. Verify: `./mvnw verify -pl acceptance -am` green.
- [ ] T4 Red then green e2e: module `e2e`, glue with `tool-choice` choice, execution on the server, threshold 4 out of 5; red in replay without cassette ("no choice recorded"), cassette recorded with Haiku on v1, green in replay.
- [ ] T5 Proof on a temporary copy where only the `refund_ticket` description changes: acceptance green, e2e replay red, e2e live red; e2e live green on v1. Outputs and cost in `resultats/20261220-acceptance/`.
- [ ] T6 `./mvnw clean verify`, PIT on `club-server`, README (test tree: who runs what, when), CI workflows.

## Risks

| Risk | Mitigation |
|---|---|
| State shared between scenarios (one Spring context) | `Given` buys the ticket again: `TicketOffice.buy` resets it to purchased |
| The model answers in text on the unknown ticket | measured in live mode before recording; the scenario stays if 4 out of 5 |
| Cost | 3 scenarios x 5 attempts per live run, Haiku, budget `toolchoice.budget` |
