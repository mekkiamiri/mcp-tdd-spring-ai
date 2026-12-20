# Impossible

Tâches que l'agent de code n'a pas réussi à finir.
Format : date · modèle · tâche · prompt et contexte · vérification qui a échoué · cause (`demande floue`, `pas de moyen de vérifier`, `limite du modèle`).

- 2026-12-19 · modèle de l'agent de code du 19/12 · R13, tester une MCP App en Java · « R13 à remplir » dans la spec du talk · aucun hôte de test MCP Apps en Java, l'affichage passe par MCPJam (Node) ou un hôte réel · `pas de moyen de vérifier`.
- 2026-12-19 · modèle de l'agent de code du 19/12 · job `natif` de `pr.yml` (`-PnativeTest`, `native:compile`, test de fumée) · « natif en CI uniquement » · non lancé sur le poste (JVM seulement), donc non vérifié avant la première PR · `pas de moyen de vérifier`.
- 2026-12-20 · Opus 5.5 · contrôle réel avec Haiku sur v1 après le passage à `@McpTool` (5 essais, moins de 0,05 $) · « un seul contrôle réel avec Haiku sur v1 pour vérifier que les choix sont identiques » · `StatisticsTest -Dgroups=model` en erreur avant tout appel : `ANTHROPIC_BASE_URL`, `ANTHROPIC_AUTH_TOKEN` et `ANTHROPIC_API_KEY` vides dans la session, la passerelle locale de la session ne sert que le format Vertex (403 sur `/v1/messages`) ; à la place, la requête envoyée au modèle est prouvée identique sans clé (`WireMockReplayTest` strict vert sur v1, `ModelViewTest` vert sur les 8 versions) · `pas de moyen de vérifier`.
