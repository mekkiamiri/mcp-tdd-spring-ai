# Avenant au protocole Spring AI : même protocole, transport MODERN

Écrit et commité le 19/12/2026 **avant** tout passage en MODERN. Le protocole reste [`PROTOCOLE-SPRING.md`](PROTOCOLE-SPRING.md) (commit `9c2cb19`) : mêmes 4 catalogues, mêmes 11 demandes, N = 5, Haiku 5.5 et Sonnet 5.5, même message système, même classe `tests.mesures.MesureSpringAiTest`, même critère de conformité, mêmes règles d'arrêt (3 erreurs de la passerelle). Seuls changent les points ci-dessous.

## Question
Les chiffres S1 à S8 ont été mesurés sur le serveur en STATELESS (spec 2025-11-25). Le serveur est passé en MODERN (spec 2026-07-28). Les mêmes chiffres tiennent-ils ?

## Ce qui change
- Serveur : le jar en `spring.ai.mcp.server.protocol=MODERN`, lancé par catalogue sur le port 47500.
- Client : le client moderne du SDK (`io.modelcontextprotocol.modern.client.McpSyncClient`, `HttpClientMcpTransport` sur `/mcp`) et `SyncModernMcpToolCallbackProvider` sans préfixe. Le modèle voit les outils triés par nom (dépôt du serveur moderne), avec les mêmes noms, descriptions et schémas.
- Compteur d'appels du serveur : le journal `DEBUG` de `io.modelcontextprotocol.spec.McpSchema` ne concerne pas le transport moderne. À la place, le journal d'accès de Tomcat note l'en-tête `Mcp-Method` de chaque requête (obligatoire en MODERN : une requête sans lui est refusée en `-32020`). Compté : les lignes `method=tools/call`. Contrôle positif fait le 19/12 à 12 h 53, avant cet avenant : un `tools/call` envoyé à la main donne exactement une ligne `"POST /mcp HTTP/1.1" 200 method=tools/call name=chercher_match`.
- Rejeu C2 à C5 refait (0 $) ; C1 ne l'est pas, il a déjà été refait en MODERN (`20261219-modern/journal-c1-v1-enregistrement.jsonl`).
- Sorties : `resultats/20261219-modern/` (`mesures-<catalogue>-<modele>.jsonl`, `resume-<catalogue>-<modele>.txt`, `serveur-<catalogue>.txt`, `rejeu-<catalogue>.txt`).
- Plafond : aucun plafond total imposé ; chaque passage garde un budget de 0,50 $ dans la classe de mesure. Aucun passage n'est répété.

## Prédiction
**Identique à STATELESS** : le transport ne change ni le texte des outils ni le prompt, seulement leur ordre. Critère : pour chacune des 8 cases, mêmes conformes sur 55, mêmes remboursements conformes sur 35, et pour v1.1-bis Haiku `service_billet` 35 sur 35. Tout écart est rapporté tel quel, case par case. Les critères P1 à P8 du protocole restent ceux qui décident d'un verdict « vrai » ou « faux ».

| Catalogue | Haiku : conformes / 55 (remb. / 35) | Sonnet : conformes / 55 (remb. / 35) |
|---|---|---|
| v1 | 55 (35) | 55 (35) |
| v3 | 20 (0) | 20 (0) |
| v1-neutre | 54 (34) | 55 (35) |
| v1.1-bis | 14 (0) | 55 (35) |

Et : 0 `tools/call` reçu par chacun des 4 jars ; rejeu v1 vert, v3, v1-neutre et v1.1-bis rouges « cassette périmée ».

## Ce que la mesure ne dit pas
Les mêmes limites que le protocole. En plus : un écart d'une ou deux réponses sur 55 entre les deux transports peut venir du tirage du modèle (N = 5), pas du transport ; un seul passage par case ne permet pas de les séparer.

## Ajout du 19/12/2026, 13 h 20, avant la reprise des passages
- Une première série a démarré à 12 h 55 sur Spring Boot 4.1.3, puis a été **interrompue** à 13 h 03 pour monter d'abord aux versions finales (décision de l'auteur) : v1 Haiku et Sonnet, v3 Haiku et Sonnet et le rejeu v1 et v3 étaient finis, v1-neutre Haiku coupé au 12e appel. Ces fichiers sont gardés tels quels dans `20261219-modern/interrompu-boot-4.1.3/`, pour transparence ; ils n'entrent pas dans le tableau.
- Les passages repris tournent sur Spring Boot 4.2.1, Spring AI 2.1.1, SDK MCP 2.2.1 (commit `0dcc9d4`), catalogue en français, inchangé. Le reste de l'avenant ne change pas, prédiction comprise.
