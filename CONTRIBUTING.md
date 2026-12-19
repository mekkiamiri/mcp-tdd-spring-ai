# Contributing

**What it is**: the rules to propose a change to this repository.

**Goal**: every PR keeps `./mvnw verify` green without a model, and every requirement keeps its test.

**Why**: the repository backs a conference talk; a test that lies breaks the demonstration.

**How**:

1. Open the repository in the devcontainer, or install GraalVM 25 and Node 24.
2. Write the red test first, in the package of the requirement (`server-tests/src/test/java/tests/rN`). Run it, see it fail for the right reason.
3. Write the code that turns it green. No comment and no Javadoc: the test name carries the intent. Code is in English.
4. `./mvnw verify` must pass without a key. If you touch `tool-choice`: `./mvnw verify -Ppit -pl tool-choice` (threshold 80 %).
5. A test that calls a real model carries `@Tag("model")`. Give its measured cost in the PR.
6. A recorded cassette is read before commit: response headers reduced to `Content-Type`, no token, no spend, no personal path.
7. If you change a tool description, `ToolsListApprovalTest` turns red: copy `target/received-catalog.json` to `approved-catalog.json` in the same PR, and re-record the cassettes at night.
8. Larger changes follow the agent-skills method: a spec or delta spec in `agent-skills/`, a plan, an ADR for each decision.
9. Commit messages: `type(scope): description`.

**Concrete example**: adding a `transfer_ticket` tool = an R1 test (logic), an R2 test (listed), the approved catalog updated (R5), a line in `requests.tsv` (R7) and a re-recorded cassette (R8).
