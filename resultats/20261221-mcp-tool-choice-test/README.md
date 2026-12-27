# mcp-tool-choice-test sur le club du dépôt (21/12/2026)

**C'est quoi** : le module `spring` de github.com/mekkiamiri/mcp-tool-choice-test (branche `main`, `0.1.0-SNAPSHOT`, installé en local) lancé sur le serveur `club-server` de ce dépôt, avec le même changement de description que la démo 1.

**Comment** : un projet jetable hors du dépôt (`pom.xml` ici), qui copie `club-server/src/main` et ajoute trois classes de test (copiées ici) :

- `ClubContractTest` : `@McpToolChoiceTest` + `McpContractTester`, contrat approuvé `mcp-contract.approved.json` ;
- `ClubToolChoiceTest` : `@McpToolChoiceTest` + `ToolChoiceTester`, la phrase du supporter du scénario Cucumber, 5 essais, seuil 4 ;
- `TestModel` : le `ChatModel` Anthropic (`claude-haiku-5-5`) fourni par le test, utilisé seulement en `record`.

Le 21/12, le module n'était pas encore sur Maven Central : ce dépôt ne le déclarait donc pas en dépendance. **Mise à jour du 27/12/2026** : la version 0.1.1 y est publiée, et ces deux tests tournent maintenant dans le module `club-tool-choice`.

**Résultats** (`contrat.txt`, `choix.txt`) :

| Étape | Mode | Modèle appelé | Résultat |
|---|---|---|---|
| contrat, description d'origine | — | non | vert |
| contrat, description changée | — | non | rouge, 1 changement, ancienne et nouvelle phrase |
| choix, description d'origine | `record` | oui, 5 fois | 5 sur 5 `refund_ticket`, fichier approuvé écrit (3825 jetons en entrée, 300 en sortie) |
| choix, description d'origine | `replay` | non | vert |
| choix, description changée | `replay` | non | rouge : `tool 'refund_ticket': description or input schema changed` |
| choix, description changée | `record` | oui, 5 fois | rouge : 0 sur 5, aucun outil, Wilson 0,00 – 0,43 |

Description changée : `Refunds a purchased ticket. Reserved for matches cancelled by the club.` (catalogue v3, `resultats/20261220-acceptance/description-v3.diff`).
