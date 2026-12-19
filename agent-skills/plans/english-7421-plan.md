# Implementation Plan: code in English, measures redone on the English catalog

Source spec: [`../SPEC-english-7421.md`](../SPEC-english-7421.md)
Tasks: [`english-7421-todo.md`](english-7421-todo.md)

## Overview

Translate every identifier, text and resource under `src/` to English with one name mapping (spec, section New Behavior), keep each tool's behaviour, re-record the three cassettes on the English catalog, then run the same 440-call protocol under an amendment committed beforehand. Last, update the slides with the English code and numbers.

## Architecture Decisions

- **One mapping, applied in three passes.** `tool-choice` first (pure rename, no text the model reads, stays green), then the tests of `club-server`, `server-tests` and `agent` in English (red: they name classes and texts that do not exist yet), then the production code and resources (green). This keeps one red commit and one green commit for the part that changes what the model reads.
- **The choice cassette changes format.** Its JSON keys become English (`requests`, `fingerprint`, `choices`, `tool`, `answer`). During the `tool-choice` rename the tracked cassette is converted key by key, fingerprint untouched, so replay stays green before the catalog changes.
- **Catalog version names.** `v1-neutre` and `v1.1-discret` become `v1-neutral` and `v1.1-discreet`; result files follow the code names.
- **Amendment before measuring.** `resultats/PROTOCOLE-SPRING-ENGLISH.md` is committed before the first model call (cassette recordings included), with the prediction "same trends".
- **Slides prose stays French.** Only code, tool names, descriptions, requests and numbers change; the French translation of the English description goes to the speaker notes.

## Dependency Graph

```
tool-choice rename (T3)
    └── tests in English, red (T4)
            └── production code in English + approved catalog (T5)
                    ├── amendment committed (T2) ──> cassettes re-recorded (T6) ──> 440 calls (T8)
                    ├── CI, conformance script, README, docs (T7)
                    └── verify, PIT, AOT, conformance evidence (T7)
                                └── slides (T9) ──> copy to slides/ (T10)
```

## Risks and Mitigations

| Risk | Impact | Mitigation |
|---|---|---|
| A translation shifts the meaning of a measured text | High | The two measured texts are quoted French and English side by side in the spec and the amendment; the author reviews them |
| English catalog changes the numbers | Medium | Prediction "same trends" written before; every gap stated as is, case by case |
| `tools/list` order changes (server sorts by name) and breaks WireMock cassettes | Medium | Cassettes re-recorded after the rename, never hand-edited |
| A French word survives in `src/` | Low | Final `grep` over `*/src` for the domain words and for accented letters |
| Another Maven build runs on the workstation | Low | `memory_pressure -Q` at least 30 % free and `pgrep -x k6` empty before each `./mvnw` |

## Open Questions

See the spec: wording "fan", "Reserved for", "fr by default"; commit messages stay French.
