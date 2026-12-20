# ADR-acceptance-7421: one feature file, two glues

Status: accepted, to be reviewed by the author. Date: 20/12/2026.

## Context

The acceptance tests and the end-to-end tests must tell the same story (refund, exchange, unknown ticket) so the room sees that the scenario did not change, only who reads it: the protocol, or a model.

## Decision

- One file, `features/ticket_office.feature`, added as a test resource by the `acceptance` and `e2e` modules.
- The `When` step carries both: the intent in its text (read by the acceptance glue, which calls the tool), the fan's words in a doc string (read by the e2e glue, which gives them to the model).
- The e2e glue executes the chosen call on the real server, so `Then` checks the effect as in acceptance. The choice comes from `tool-choice` (`Model.choose`, cassette bound to the `tools/list` fingerprint); no new choice engine.
- `Given` sets the ticket through the `TicketOffice` bean; the state is read through `TicketStates` in the `club-server` test-jar. No new MCP tool: a tool would change what the model reads.

## Consequences

- In acceptance, "refund_ticket is called" is true by construction; the checks that matter there are the server answer and the ticket state.
- A description change leaves acceptance green and turns e2e red: stale cassette in a pull request, threshold failure in live mode.
