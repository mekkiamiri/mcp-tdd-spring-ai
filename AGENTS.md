# Consignes pour l'agent de code

- Lire `LEARNINGS.md` en début de session ; y ajouter une ligne à chaque correction demandée. Noter dans `IMPOSSIBLE.md` une tâche non finie.
- Code 100 % en anglais (paquets, classes, tests, outils MCP, descriptions, demandes, messages) : spec `agent-skills/SPEC.md`, ADR `agent-skills/decisions/ADR-013-code-in-english.md`. Les docs de `resultats/` restent en français.
- Méthode agent-skills : spec (ou spec delta `agent-skills/SPEC-<changement>.md`), plan dans `agent-skills/plans/`, décisions en ADR dans `agent-skills/decisions/`.
- `./mvnw verify` doit rester vert sans modèle. Les tests qui appellent un modèle portent `@Tag("model")`.
- TDD : le test rouge d'abord, dans le paquet de l'exigence (`tests.rN`), puis le code.
- Code sans commentaire ni docstring.
- Aucun secret écrit : les variables `ANTHROPIC_*` viennent de l'environnement. Cassettes : en-têtes de réponse réduits à `Content-Type`.
- Toute description d'outil changée change ce que lit le modèle : approbation (R5), cassettes réenregistrées, mesures refaites sous un avenant au protocole écrit avant.
- JVM seulement sur le poste ; l'image native se construit en CI.
- Commits `type(portée): description` en français, sans mention d'outil d'IA ni ligne de co-auteur.
