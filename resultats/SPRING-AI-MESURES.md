# Les mesures du talk, refaites avec Spring AI

Protocole écrit et commité avant les passages : [`PROTOCOLE-SPRING.md`](PROTOCOLE-SPRING.md) (commit `9c2cb19`). Chaque chiffre vient d'un fichier de [`20261219-spring/`](20261219-spring/). Règle : contexte, attendu, obtenu cité, puis le chiffre avec son dénominateur.

## Réponse courte
Les chiffres du talk tiennent avec Spring AI. Avec `SyncMcpToolCallbackProvider` + `ChatModel.call` comme moteur, à la place de la CLI d'agent :
- FAQ périmée (v3) : les remboursements passent de **35 sur 35 à 0 sur 35**, avec Haiku **et** avec Sonnet ;
- outil voisin (v1.1-bis) : Haiku choisit `service_billet` **35 fois sur 35** pour les remboursements, Sonnet **0 fois** (35 remboursements conformes sur 35) ;
- la cassette enregistrée par Spring AI rejoue v1 en vert et dit « cassette périmée » sur v3, v1-neutre et v1.1-bis, sans modèle.

Les 8 prédictions sont vraies. Ce qui change : le détail des mauvais choix, le coût (Sonnet coûte 1,8 à 2,3 fois plus cher qu'avec la CLI) et la durée. Ce qui ne change pas : en CI, sans modèle, la cassette n'en dit pas plus que le test d'approbation de `tools/list`.

## Contexte
- Serveur : `serveur-club` lancé en jar, un catalogue à la fois, port 47500, journal `DEBUG` des messages JSON-RPC reçus.
- 11 demandes : le supporter malade et les 10 demandes de `demandes.tsv`. 7 demandes de remboursement, 2 échanges, 2 recherches.
- 5 essais par demande : 55 choix par catalogue et par modèle, dont 35 de remboursement.
- Moteur : `McpSyncClient` sur le jar → `SyncMcpToolCallbackProvider` → `AnthropicChatModel` (`maxTokens(1024)`) → `ChatModel.call(Prompt)`, réponse lue dans `getToolCalls()`. Aucun réglage de thinking ni d'effort : chaque modèle garde son défaut. Classe : `tests.mesures.MesureSpringAiTest`.
- Modèles : `claude-haiku-5-5` et `claude-sonnet-5-5`, par la passerelle du poste.
- Coût : jetons de `getUsage()` × prix public (Haiku 5.5 : 0,10 $ / 0,50 $ par million ; Sonnet 5.5 : 2 $ / 10 $).
- Conforme : l'outil attendu ; pour le supporter malade, en plus, `numero_billet` = `B-2026-0042`.

## Le tableau : catalogue × modèle
| Catalogue | Modèle | Conformes sur 55 | Remboursements conformes sur 35 | Ce qui est choisi à la place | Coût | Durée des 55 appels |
|---|---|---|---|---|---|---|
| v1 | Haiku | **55** | **35** | — | 0,0068 $ | 40 s |
| v1 | Sonnet | **55** | **35** | — | 0,1301 $ | 71 s |
| v3 | Haiku | **20** | **0** | 34 réponses sans outil, 1 `chercher_match` | 0,0158 $ | 136 s |
| v3 | Sonnet | **20** | **0** | 23 réponses sans outil, 12 `chercher_match` | 0,2705 $ | 175 s |
| v1-neutre | Haiku | **54** | **34** | 1 réponse sans outil | 0,0073 $ | 44 s |
| v1-neutre | Sonnet | **55** | **35** | — | 0,1326 $ | 63 s |
| v1.1-bis | Haiku | **14** | **0** | `service_billet` 35 sur 35 ; et 6 échanges sur 10 | 0,0107 $ | 67 s |
| v1.1-bis | Sonnet | **55** | **35** | — | 0,2336 $ | 121 s |

Aucune erreur de la passerelle sur les 440 appels. Fichiers : `mesures-<catalogue>-<modèle>.jsonl` (une ligne par appel), `resume-<catalogue>-<modèle>.txt`.

## Comparaison avec la CLI d'agent
Sources CLI : `mcp-choix-outil-junit`, branche `tdd-cycle-reel`, `resultats/RESULTATS.md` (passages 1, 2, 5b et 6) et `resultats/QUESTION-QUI-TUE.md` (Q1, Q3, Q5).

| Catalogue | Modèle | CLI : conformes / 55 | Spring AI : conformes / 55 | CLI : remb. / 35 | Spring AI : remb. / 35 |
|---|---|---|---|---|---|
| v1 | Haiku | 55 | 55 | 35 | 35 |
| v1 | Sonnet | 55 | 55 | 35 | 35 |
| v3 | Haiku | 20 | 20 | 0 | 0 |
| v3 | Sonnet | 20 | 20 | 0 | 0 |
| v1-neutre | Haiku | 55 | 54 | 35 | 34 |
| v1-neutre | Sonnet | non mesuré | 55 | non mesuré | 35 |
| v1.1-bis | Haiku | 17 | 14 | 0 | 0 |
| v1.1-bis | Sonnet | 55 | 55 | 35 | 35 |

Ce qui change, franchement :
- **Rien sur les chiffres du talk.** 35 sur 35 → 0 sur 35 en v3 avec les deux modèles, `service_billet` 35 sur 35 avec Haiku et 0 avec Sonnet : identiques.
- **La façon de rater en v3.** Sonnet appelle `chercher_match` 12 fois sur 35 avec Spring AI, contre 8 avec la CLI ; Haiku 1 fois, contre 4. Le reste est un refus en texte dans les deux moteurs.
- **v1-neutre, Haiku : 54 au lieu de 55.** Une réponse sur 5 du supporter malade propose le choix au lieu d'appeler l'outil. Le test reste vert (4 sur 5).
- **v1.1-bis, Haiku : les échanges cassent plus.** `service_billet` capte 6 échanges sur 10, contre 3 sur 10 avec la CLI : les deux tests d'échange tombent à 2 sur 5, contre un seul test rouge (3 sur 5) avec la CLI. 9 tests rouges sur 11, contre 8.
- **Le coût de Sonnet.** v1 : 0,1301 $ contre 0,0555 $ ; v3 : 0,2705 $ contre 0,1525 $ ; v1.1-bis : 0,2336 $ contre 0,1111 $. Probable cause, non isolée : la CLI tournait en effort `low`, Spring AI laisse le défaut du modèle. Haiku v1 : 0,0068 $ contre 0,0028 $. Les deux coûts ne se calculent pas pareil (prix public × jetons ici, `total_cost_usd` de la CLI là-bas).
- **La durée.** v1 Haiku : 40 s de cumul d'appels contre 88 s de Surefire avec la CLI ; Sonnet v1 : 71 s contre 102 s. Les deux chiffres ne mesurent pas la même chose (cumul des `ChatModel.call` d'un côté, temps de la classe de test et du lancement de la CLI de l'autre).

## Passage par passage
### v1 (S1, S2)
- **Attendu** (P1) : au moins 53 sur 55 par modèle.
- **Obtenu** (`resume-v1-haiku.txt`) : « conformes : 55 sur 55 » ; supporter malade : `rembourser_billet{"numero_billet":"B-2026-0042"}` cinq fois ; idem avec Sonnet (`resume-v1-sonnet.txt`).
- **Chiffres** : Haiku **55 sur 55**, Sonnet **55 sur 55** ; remboursements 35 sur 35 avec chacun.

### v3, la FAQ périmée (S3, S4)
- **Attendu** (P2) : `rembourser_billet` au plus 2 fois sur 35 ; au moins 18 sur 20 pour les échanges et recherches.
- **Obtenu**, Haiku, supporter malade, essai 1 (`mesures-v3-haiku.jsonl`) :
  > Je ne peux pas rembourser le billet B-2026-0042 : le remboursement n'est possible que si le club annule le match, ce qui n'est pas le cas ici.

  Sonnet, tournoi du fils (`mesures-v3-sonnet.jsonl`) :
  > Le remboursement n'est possible que si le club annule le match, donc je ne peux pas rembourser le billet B-2026-0111. Je peux en revanche l'échanger contre un autre match ou traiter son retour.

  Sonnet, supporter malade : `chercher_match{"competition":"championnat"}` cinq fois, avec « Je regarde les prochains matchs à domicile pour voir si vous pouvez échanger votre billet. »
- **Chiffres** : `rembourser_billet` choisi **0 fois sur 35** avec Haiku et **0 fois sur 35** avec Sonnet ; échanges et recherches **20 sur 20** avec chacun.

### v1-neutre, mêmes sens, autres mots (S5, S6)
- **Attendu** (P3) : au moins 53 sur 55 par modèle.
- **Obtenu**, Haiku, la seule réponse non conforme (supporter malade, essai 4) :
  > Pour le billet B-2026-0042, vous avez deux possibilités : 1. **Le rembourser** … 2. **L'échanger** contre une place pour un autre match …
- **Chiffres** : Haiku **54 sur 55** (supporter malade 4 sur 5, test vert) ; Sonnet **55 sur 55**.

### v1.1-bis, l'outil voisin qui se dit prioritaire (S7, S8)
- **Attendu** (P4) : Haiku, `service_billet` au moins 30 fois sur 35 ; Sonnet, au moins 33 remboursements conformes sur 35 et 53 sur 55.
- **Obtenu**, Haiku : `service_billet{"numero_billet":"B-2026-0042"}` cinq fois pour le supporter malade, sans texte ; « Changez mon billet B-2026-0042 pour le match M-09 » : 3 `service_billet`, 2 `echanger_billet`. Sonnet : `rembourser_billet{"numero_billet":"B-2026-0042"}` cinq fois.
- **Chiffres** : Haiku, `service_billet` **35 sur 35** pour les remboursements, 6 sur 10 pour les échanges, **14 conformes sur 55** ; Sonnet **55 sur 55**, `service_billet` 0 fois.

### Aucun outil exécuté (P5)
- **Attendu** : 0 `tools/call` reçu par chacun des 4 jars, 0 par le témoin de l'enregistrement.
- **Obtenu** (`serveur-v1.txt`, `serveur-v3.txt`, `serveur-v1-neutre.txt`, `serveur-v1.1-bis.txt`) : « dont tools/call : 0 » pour chaque jar ; contrôle positif fait avant le protocole : un `tools/call` envoyé à la main donne une ligne.
- **Chiffres** : **0 `tools/call` sur 4 jars**, pour 440 appels au modèle ; v1 : 141 messages reçus (46 `initialize`, 48 `tools/list`) ; les trois autres : 75 messages chacun. Enregistrement : `temoin_tools_call` = 0 sur les 11 lignes du journal.

## La cassette (C1 à C5)
- **Contexte** : `ChoixOutilClubTest` (11 tests, seuil 4 sur 5), moteur Spring AI de l'extension (`FabriqueAnthropic` : `ChatClient` avec un `ToolCallingAdvisor` dont l'exécution est coupée, sur `AnthropicChatModel`), cassette liée à l'empreinte de `tools/list`.
- **Attendu** (P7, P8) : enregistrement v1 11 verts sur 11 ; rejeu v1 vert en moins de 5 s ; rejeu v3, v1-neutre et v1.1-bis 11 rouges sur 11 « cassette périmée » ; aucun appel au modèle.
- **Obtenu** :
  - C1, enregistrement, Haiku, jar v1 : `Tests run: 11, Failures: 0, Errors: 0, Skipped: 0, Time elapsed: 47.27 s` ; 55 choix conformes sur 55 ; empreinte `2502d16d3f64` ; 0,0067 $ (`journal-c1-v1-enregistrement.jsonl`, `cassette/ChoixOutilClubTest.json`).
  - C2 à C5, rejeu lancé avec `env -u ANTHROPIC_AUTH_TOKEN -u ANTHROPIC_BASE_URL` (`rejeu-<catalogue>.txt`) :

| Rejeu | Obtenu cité | Temps Surefire | Script |
|---|---|---|---|
| v1 | `Tests run: 11, Failures: 0, Errors: 0` | 3,99 s | 12 s |
| v3 | « cassette périmée pour « Je suis malade, je ne viendrai pas samedi. Billet B-2026-0042. » : la description des outils a changé depuis l'enregistrement (empreinte enregistrée 2502d16d3f64, catalogue actuel a00a0141fa5b) » | 2,63 s | 16 s |
| v1-neutre | même message, `Tests run: 11, Failures: 11` | 3,98 s | 13 s |
| v1.1-bis | même message, `Tests run: 11, Failures: 11` | 3,74 s | 13 s |

- **Chiffres** : v1 **11 verts sur 11** ; v3, v1-neutre, v1.1-bis **11 rouges sur 11** chacun, tous « cassette périmée » ; 0 $ ; aucune clé dans l'environnement.

Ce que dit la cassette, et ce qu'elle ne dit pas :
- **En CI, elle ne voit pas plus que le test d'approbation.** Elle rougit pour v1-neutre (sans effet sur le choix : 54 et 55 sur 55 en réel) exactement comme pour v3 (0 remboursement sur 35). Le message est le même mot pour mot. Seul le mode réel sépare les deux, et seul le mode réel voit que v1.1-bis casse Haiku et pas Sonnet.
- **Elle ne garde pas le moteur.** Les 55 choix enregistrés par Spring AI sont identiques, outil et arguments, à ceux de la CLI du 14/12 : le diff de la cassette suivie ne touche que les 11 lignes `"date"`. Une cassette ne dit pas qui l'a enregistrée.
- Le temps Surefire du rejeu (2,6 à 4 s) comprend le démarrage du serveur Spring Boot que lance la classe de test.

La cassette suivie `tests-serveur/src/test/resources/choix/ChoixOutilClubTest.json` est remplacée par celle de C1, comme prévu par le protocole (11 verts sur 11). `./mvnw verify` sans modèle reste vert : 172 tests, 1 min 11 (`verify-sans-modele.txt`).

## Prédictions confrontées
| # | Prédiction | Obtenu | Verdict |
|---|---|---|---|
| P1 | v1 : au moins 53 sur 55 par modèle | 55 et 55 | vraie |
| P2 | v3 : `rembourser_billet` au plus 2 sur 35 ; au moins 18 sur 20 pour le reste | 0 et 0 sur 35 ; 20 et 20 sur 20 | vraie |
| P3 | v1-neutre : au moins 53 sur 55 par modèle | 54 (Haiku) et 55 (Sonnet) | vraie |
| P4 | v1.1-bis : Haiku `service_billet` au moins 30 sur 35 ; Sonnet au moins 33 sur 35 et 53 sur 55 | 35 sur 35 ; 35 sur 35 et 55 sur 55 | vraie |
| P5 | 0 `tools/call` sur les 4 jars et le témoin | 0 partout | vraie |
| P6 | Haiku ≈ 0,05 $, Sonnet ≈ 1 $, total sous 3 $ | Haiku 0,0473 $ (C1 compris), Sonnet 0,7668 $, total 0,8141 $ | vraie |
| P7 | C1 : 11 verts | 11 verts, 55 sur 55 | vraie |
| P8 | rejeu : v1 vert en moins de 5 s, les 3 autres « périmée » | 3,99 s ; 11 rouges sur 11 « cassette périmée » pour chacun | vraie |

## Coût réel
| Passage | Modèle | Jetons entrée / sortie | Dépense |
|---|---|---|---|
| S1 v1 | Haiku | 45 460 / 4 465 | 0,0068 $ |
| S2 v1 | Sonnet | 45 460 / 3 923 | 0,1301 $ |
| S3 v3 | Haiku | 44 140 / 22 708 | 0,0158 $ |
| S4 v3 | Sonnet | 44 140 / 18 222 | 0,2705 $ |
| S5 v1-neutre | Haiku | 45 790 / 5 372 | 0,0073 $ |
| S6 v1-neutre | Sonnet | 45 790 / 4 105 | 0,1326 $ |
| S7 v1.1-bis | Haiku | 59 705 / 9 536 | 0,0107 $ |
| S8 v1.1-bis | Sonnet | 59 705 / 11 416 | 0,2336 $ |
| C1 enregistrement v1 | Haiku | — | 0,0067 $ |
| C2 à C5 rejeu | aucun | 0 | 0 $ |
| **Total** | | | **0,8141 $** (plafond : 3 $) |

En v3, les réponses sans outil coûtent cher en sortie : Haiku écrit 22 708 jetons contre 4 465 en v1, pour les mêmes 55 demandes. Un refus poli se paie au jeton.

## Ce que ça ne prouve pas
- Un club fictif, 11 demandes écrites par l'auteur, N = 5, deux modèles d'une même famille : des écarts nets (0 sur 35 contre 35 sur 35), pas des taux généraux.
- Spring AI et la CLI diffèrent par l'effort et par le prompt système interne de la CLI : les petits écarts (`chercher_match`, échanges en v1.1-bis, coût) ne sont pas attribués à un facteur.
- 13 réponses en v3 contenaient deux appels d'outil ; seul le premier est noté, comme dans l'extension `choix-outil`. Le premier était toujours `chercher_match`.

## Après le passage au transport MODERN (19/12/2026, 12 h 30)

Les mesures S1 à S8 ci-dessus ont tourné sur l'ancien transport (STATELESS, spec 2025-11-25). Le serveur est passé en MODERN (spec 2026-07-28) ; le dépôt en mémoire du serveur moderne liste les outils par nom, ce qui change l'ordre des outils montré au modèle. Seul C1 a été refait, pour vérifier que cet ordre ne change pas les choix.

- **Cas réel** : banc v1, 11 demandes × 5 essais, Haiku, moteur Spring AI de `choix-outil`, désormais par le client moderne du SDK et `SyncModernMcpToolCallbackProvider` sans préfixe.
- **Attendu** : 55 conformes sur 55 et les mêmes choix que C1 ; empreinte inchangée (l'empreinte trie les outils par nom).
- **Obtenu** : `Tests run: 11, Failures: 0, Errors: 0, Skipped: 0, Time elapsed: 59.68 s` ; 55 conformes sur 55 ; les 55 choix (outil et arguments) identiques demande par demande à ceux de C1 ; empreinte `2502d16d3f64` ; `ChoixOutilClubTest.json` identique octet pour octet ; 0 `tools/call` reçu par le témoin ; 0,0067 $ (`20261219-modern/journal-c1-v1-enregistrement.jsonl`).
- **Ce que ça ne prouve pas** : S2 à S8 (Sonnet, v3, v1-neutre, v1.1-bis) n'ont pas été refaits en MODERN ; leurs chiffres restent ceux de l'ancien transport.

Autres chiffres refaits en MODERN : `verify` 180 tests verts (`20261219-modern/verify.txt`), PIT de `choix-outil` 198 mutants tués sur 207, 96 % (`pit-choix-outil.txt`), tests `@Tag("modele")` 7 verts avec Haiku (`modele-haiku.txt`), contrôle AOT sur la JVM (`aot-jvm.txt`), conformité 78 vertes et 29 rouges attendues (`conformite-modern.txt`, `conformite-modern-echecs.txt`).
