# Spec delta: three tests in CI, and what each one proves

- **Why**: a crafter separates tests that isolate the LLM from integration tests that call it. The talk and the README mixed them.
- **Contract** (`ClubContractTest`): no LLM, ever. Every pull request. Says what changed. Not enough alone: it does not say whether the model still picks the right tool.
- **Record** (`ClubToolChoiceTest`, `toolchoice.mode=record`): integration with the real LLM. On a workstation to write the approved file, then in CI on `main`, where a deployment would follow. In CI it writes to `target/`, never to the approved file.
- **Replay** (`ClubToolChoiceTest`, default mode): the LLM is replaced by its approved answers. Every pull request.
- **Workflow**: `.github/workflows/mcp-tests.yml`, one job per test. Without the `ANTHROPIC_API_KEY` secret, `record` is skipped with a warning that says the real LLM was not tested.
- **Success**: contract and replay green without a key; `record` red when the model stops picking the tool.
