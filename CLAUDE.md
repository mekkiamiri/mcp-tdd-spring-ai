# Consignes pour l'agent de code

- Lire `LEARNINGS.md` en début de session ; y ajouter une ligne à chaque correction demandée. Noter dans `IMPOSSIBLE.md` une tâche non finie.
- `./mvnw verify` doit rester vert sans modèle. Les tests qui appellent un modèle portent `@Tag("modele")`.
- TDD : le test rouge d'abord, dans le paquet de l'exigence (`tests.rN`), puis le code.
- Code sans commentaire ni docstring.
- Aucun secret écrit : les variables `ANTHROPIC_*` viennent de l'environnement. Cassettes : en-têtes de réponse réduits à `Content-Type`.
- JVM seulement sur le poste ; l'image native se construit en CI.
- Commits `type(portée): description` en français, sans mention d'outil d'IA ni ligne de co-auteur.
