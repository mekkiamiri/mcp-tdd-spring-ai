# ADR-013: Code, tools, descriptions and requests in English

## Status
Accepted (by delegation while the author was away, to be reviewed)

## Date
2026-12-19

## Context
The author asked for 100 % English code. The talk targets international conferences; reviewers must read the repository without French. The catalog is also what the model reads, so translating it can move the measured numbers.

## Decision
Translate every identifier, text and resource under `src/` with one mapping ([spec delta](../SPEC-english-7421.md)), translate the measured texts faithfully, and redo the 440-call protocol on the English catalog under an amendment committed beforehand (`resultats/PROTOCOLE-SPRING-ENGLISH.md`).

## Alternatives Considered
- Keep the French catalog, translate only identifiers: rejected, the slides would show French tool descriptions to an English-speaking room.
- Translate without re-measuring: rejected, the numbers of the talk would describe a catalog nobody sees.

## Consequences
Slides prose stays French with English code; `resultats/` keeps French prose and the French runs as history; commit messages stay French (`CLAUDE.md`).
