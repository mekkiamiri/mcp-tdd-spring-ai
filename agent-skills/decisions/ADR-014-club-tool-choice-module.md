# ADR-014: The club server tested with mcp-tool-choice-test, in its own module

## Status
Accepted

## Date
2026-12-27

## Context
The talk shows `ClubContractTest` and `ClubToolChoiceTest`, but they only ran in a throwaway project: `mcp-tool-choice-test` was not on Maven Central. Version 0.1.1 is.

## Decision
A `club-tool-choice` module holds both tests, with the approved files recorded on 2026-12-21. It is separate from `club-server`, so the server and its native tests do not depend on the tool.

## Consequences
`./mvnw verify` replays them without a model or a key. A changed tool description turns both red: run `./mvnw test -pl club-tool-choice -am -Dtoolchoice.mode=record`, review the diff, commit.
