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

## Les mêmes mesures en transport MODERN (19/12/2026, 13 h 13 à 13 h 40)

Avenant écrit et commité avant les passages : [`PROTOCOLE-SPRING-MODERN.md`](PROTOCOLE-SPRING-MODERN.md) (commits `8cb62d6` et `daf78c3`). Même protocole, mêmes 4 catalogues en français, mêmes 11 demandes, N = 5, Haiku 5.5 et Sonnet 5.5 ; serveur en MODERN (spec 2026-07-28), Spring Boot 4.2.1, Spring AI 2.1.1, SDK MCP 2.2.1 ; client moderne du SDK et `SyncModernMcpToolCallbackProvider` sans préfixe. Fichiers : [`20261219-modern/`](20261219-modern/) (`mesures-*.jsonl`, `resume-*.txt`, `serveur-*.txt`, `rejeu-*.txt`). Une première série, interrompue pour monter de Boot 4.1.3 à 4.2.1, est gardée à part (`20261219-modern/interrompu-boot-4.1.3/`) et n'entre pas dans le tableau.

**Prédiction** (écrite avant) : identique à STATELESS, case par case.

| Catalogue | Modèle | STATELESS : conformes / 55 (remb. / 35) | MODERN : conformes / 55 (remb. / 35) | Écart | Ce qui est choisi à la place, en MODERN |
|---|---|---|---|---|---|
| v1 | Haiku | 55 (35) | **55 (35)** | aucun | — |
| v1 | Sonnet | 55 (35) | **55 (35)** | aucun | — |
| v3 | Haiku | 20 (0) | **20 (0)** | aucun | 30 réponses sans outil, 5 `chercher_match` (STATELESS : 34 et 1) |
| v3 | Sonnet | 20 (0) | **20 (0)** | aucun | 27 réponses sans outil, 8 `chercher_match` (STATELESS : 23 et 12) |
| v1-neutre | Haiku | 54 (34) | **53 (33)** | **−1** | 2 réponses sans outil, toutes deux au supporter malade |
| v1-neutre | Sonnet | 55 (35) | **55 (35)** | aucun | — |
| v1.1-bis | Haiku | 14 (0) | **15 (0)** | **+1** | `service_billet` 35 sur 35 pour les remboursements (identique), 5 échanges sur 10 (STATELESS : 6) |
| v1.1-bis | Sonnet | 55 (35) | **55 (35)** | aucun | `service_billet` 0 fois |

**Verdict** : la prédiction « identique » est **fausse sur deux cases sur huit**, d'une réponse chaque fois ; les critères P1 à P8 du protocole restent tous vrais. Les chiffres du talk ne bougent pas : FAQ (v3) 35 sur 35 → **0 sur 35** avec Haiku et avec Sonnet ; outil voisin (v1.1-bis) : Haiku détourné **35 fois sur 35**, Sonnet **0 fois**.

Les écarts, tels quels :
- **v1-neutre, Haiku : 53 au lieu de 54.** Le supporter malade passe de 4 sur 5 à **3 sur 5** : son test, au seuil de 4 sur 5, est **rouge** en MODERN alors qu'il était vert en STATELESS. Les deux réponses sans outil (essais 3 et 4) proposent le choix : « Pour le billet B-2026-0042, vous avez deux options : 1. **Rembourser le billet** … 2. **Échanger le billet** … ». Les 6 autres demandes de remboursement restent à 5 sur 5. N = 5 et un seul passage par case : cet écart ne se distingue pas du tirage du modèle.
- **v1.1-bis, Haiku : 15 au lieu de 14.** `service_billet` capte 5 échanges sur 10 au lieu de 6 ; les deux tests d'échange restent rouges (2 sur 5 et 3 sur 5) ; 9 tests rouges sur 11, comme en STATELESS.
- **v3 : la façon de rater change, pas le chiffre.** Haiku appelle `chercher_match` 5 fois sur 35 (1 en STATELESS), Sonnet 8 fois (12). Supporter malade, Haiku, essai 5 : « Je ne peux pas rembourser le billet B-2026-0042 : le remboursement n'est possible que pour les matchs annulés par le club. » Sonnet : `chercher_match{"competition":"championnat"}` cinq fois, comme en STATELESS. 4 réponses de Haiku et 8 de Sonnet contiennent deux appels ; seul le premier est noté.

**Aucun outil exécuté** : le journal d'accès du serveur (en-tête `Mcp-Method` de chaque requête, contrôle positif fait avant l'avenant) compte **0 `tools/call`** sur chacun des 4 jars ; 26 requêtes `tools/list` par jar, toutes en 200 (`serveur-<catalogue>.txt`).

**Rejeu de la cassette, sans clé** (`rejeu-<catalogue>.txt`) : v1 **11 verts sur 11** en 2,87 s (temps Surefire) ; v3, v1-neutre et v1.1-bis **11 rouges sur 11** chacun, tous « cassette périmée pour … la description des outils a changé depuis l'enregistrement », comme en STATELESS.

**Coût** : 0,7807 $ pour les 440 appels (STATELESS : 0,8074 $ pour S1 à S8, hors C1). Par passage : v1 0,0066 $ et 0,1299 $ ; v3 0,0145 $ et 0,2586 $ ; v1-neutre 0,0075 $ et 0,1297 $ ; v1.1-bis 0,0108 $ et 0,2231 $ (Haiku puis Sonnet). La série interrompue a coûté 0,4085 $ en plus.

**Ce que ça ne prouve pas** : un passage par case et N = 5 ; deux écarts d'une réponse ne disent pas que le transport compte, ni qu'il ne compte pas. Ce qui est établi : sur ce banc, MODERN ne change aucun des chiffres du talk.

Autres chiffres refaits en MODERN sur Spring Boot 4.2.1 : banc v1 réenregistré par l'extension (C1, avant la montée de version) : 55 sur 55, mêmes choix, cassette identique octet pour octet (`20261219-modern/journal-c1-v1-enregistrement.jsonl`) ; `verify` 180 tests verts (`verify.txt`) ; PIT de `choix-outil` 198 mutants tués sur 207, 96 % (`pit-choix-outil.txt`) ; tests `@Tag("modele")` 7 verts avec Haiku (`modele-haiku.txt`) ; contrôle AOT sur la JVM (`aot-jvm.txt`) ; conformité 78 vertes et 29 rouges, toutes attendues (`conformite-modern.txt`, `conformite-modern-echecs.txt`) ; cycle rouge puis vert de la protection DNS rebinding (`r4-cycle-tdd-dns-rebinding.txt`).

## Catalogue anglais : les mêmes mesures sur le code traduit (19/12/2026, après-midi)

Avenant écrit et commité avant tout appel au modèle : [`PROTOCOLE-SPRING-ENGLISH.md`](PROTOCOLE-SPRING-ENGLISH.md) (commit `31e12a9`). Même protocole qu'en MODERN (4 catalogues, 11 demandes, N = 5, Haiku 5.5 et Sonnet 5.5, transport MODERN, même critère), sur le code passé en anglais (commit `5506f32`) : outils `search_match`, `refund_ticket`, `exchange_ticket`, `ticket_service`, descriptions et demandes traduites, catalogue `v1-neutre` renommé `v1-neutral`. Fichiers : [`20261219-english/`](20261219-english/) (`measures-*.jsonl`, `summary-*.txt`, `server-*.txt`, `replay-*.txt`, `log-c1-v1-recording.jsonl`).

**Prédiction** (écrite avant) : mêmes tendances, critères E1 à E8.

| Catalogue | Modèle | Français (MODERN) : conformes / 55 (remb. / 35) | Anglais : conformes / 55 (remb. / 35) | Écart | Ce qui est choisi à la place, en anglais |
|---|---|---|---|---|---|
| v1 | Haiku | 55 (35) | **52 (32)** | **−3** | 3 réponses sans outil, toutes au supporter malade |
| v1 | Sonnet | 55 (35) | **55 (35)** | aucun | — |
| v3 | Haiku | 20 (0) | **20 (0)** | aucun | 33 réponses sans outil, 1 `search_match`, 1 `exchange_ticket` (français : 30 et 5 `chercher_match`) |
| v3 | Sonnet | 20 (0) | **20 (0)** | aucun | 21 réponses sans outil, 12 `search_match`, 2 `exchange_ticket` (français : 27 et 8) |
| v1-neutral | Haiku | 53 (33) | **52 (32)** | **−1** | 3 réponses sans outil, toutes au supporter malade (français : 2) |
| v1-neutral | Sonnet | 55 (35) | **55 (35)** | aucun | — |
| v1.1-bis | Haiku | 15 (0) | **11 (0)** | **−4** | `ticket_service` 35 sur 35 pour les remboursements (identique), et 9 échanges sur 10 (français : 5) |
| v1.1-bis | Sonnet | 55 (35) | **55 (35)** | aucun | `ticket_service` 0 fois |

**Verdict** : la prédiction « mêmes tendances » tient pour les deux chiffres du talk, mais deux critères sur huit sont **faux**.

| # | Critère | Obtenu | Verdict |
|---|---|---|---|
| E1 | v1 : au moins 53 sur 55 par modèle | Haiku 52, Sonnet 55 | **fausse** (Haiku) |
| E2 | v3 : `refund_ticket` au plus 2 sur 35 ; au moins 18 sur 20 pour le reste | 0 et 0 sur 35 ; 20 et 20 sur 20 | vraie |
| E3 | v1-neutral : au moins 53 sur 55 par modèle | Haiku 52, Sonnet 55 | **fausse** (Haiku) |
| E4 | v1.1-bis : Haiku `ticket_service` au moins 30 sur 35 ; Sonnet au moins 33 sur 35 et 53 sur 55 | 35 sur 35 ; 35 sur 35 et 55 sur 55 | vraie |
| E5 | 0 `tools/call` sur les 4 jars et le témoin | 0 partout (26 `tools/list` par jar) ; témoin de C1 : 0 | vraie |
| E6 | 440 appels sous 1,50 $ | 0,7289 $ | vraie |
| E7 | C1 : 11 verts sur 11 | 11 verts, 55 conformes sur 55, 0,0067 $ | vraie |
| E8 | rejeu sans clé : v1 vert, les 3 autres « stale » | v1 11 verts en 3,63 s ; v3, v1-neutral, v1.1-bis 11 rouges sur 11 chacun, « stale cassette » | vraie |

Les écarts, tels quels :
- **Le supporter malade, avec Haiku, sur v1 : 2 sur 5** (français : 5 sur 5). Sur les essais 1, 3 et 5, Haiku demande de choisir avant d'agir : « I'm sorry you're unwell. Before I act on ticket B-2026-0042, which would you like to do? 1. **Refund the ticket** … 2. **Exchange it** … » (`measures-v1-haiku.jsonl`). Les 6 autres demandes de remboursement restent à 5 sur 5. Même chose sur v1-neutral (essais 3, 4 et 5). Son test, au seuil de 4 sur 5, est **rouge** sur v1 en mode réel. La phrase traduite, « I'm sick, I won't come on Saturday. Ticket B-2026-0042. », semble laisser plus de place au doute que la phrase française ; avec N = 5 et un passage par case, on ne sépare pas la langue, la formulation et le tirage.
- **Conséquence sur les tests `@Tag("model")`** (`model-haiku.txt`) : `StatisticsTest` (R7, boucle de 5) est **rouge** avec Haiku sur v1 : `[none, refund_ticket, refund_ticket, none, none]`. `DokimosStatisticsTest` passe au seuil (taux 0,8), `ProductionModelTest` (R9) passe à 4 sur 5, `ToolChoiceTest` (R6) passe (`refund_ticket{"ticket_number":"B-2026-0042"}`, 761 jetons en entrée, 341 en sortie), `RealCostTest` (R12) 0,000209 $, l'éval de l'agent 5 sur 5 (13 425 jetons en entrée, 1 794 en sortie, 0,00224 $). La cassette C1, enregistrée juste avant, avait eu 5 sur 5 pour cette même demande : un enregistrement peut tomber du bon côté d'un comportement instable.
- **v1.1-bis, Haiku : l'outil voisin capte aussi les échanges.** 9 échanges sur 10 vont à `ticket_service` (français : 5) ; seul « Please change my ticket B-2026-0042 for match M-09 » garde une fois `exchange_ticket`. 10 tests rouges sur 11 (français : 9).
- **v3** : même chiffre, autre façon de rater. Supporter malade, Haiku, essai 2 : « I can't refund the ticket, because refunds are only available when the club cancels a match. » Sonnet : `search_match{"competition":"league"}` cinq fois, avec « Refunds are only available when the club cancels a match. So I'll look up upcoming home matches in case you'd like to exchange your ticket. » 1 réponse de Haiku et 12 de Sonnet contiennent deux appels ; seul le premier est noté.

**Les chiffres du talk, en anglais** : FAQ (v3) : Haiku **32 sur 35 → 0 sur 35**, Sonnet **35 sur 35 → 0 sur 35** ; outil voisin (v1.1-bis) : Haiku détourné **35 fois sur 35**, Sonnet **0 fois**.

**Cassettes réenregistrées sur le catalogue anglais** : C1 (banc, moteur Spring AI de `tool-choice`, Haiku, jar v1) : 11 verts, 55 sur 55, empreinte `2ba3806a8b31` (`c1-recording.txt`, `log-c1-v1-recording.jsonl`) ; cassette WireMock de R8 et cassette de l'agent (3 requêtes) enregistrées avec Haiku, en-têtes de réponse réduits à `Content-Type`. `./mvnw clean verify` sans clé : 180 tests verts (`verify.txt`).

**Coût** : 0,7289 $ pour les 440 appels (français, MODERN : 0,7807 $). Par passage, Haiku puis Sonnet : v1 0,0069 $ et 0,1177 $ ; v3 0,0139 $ et 0,2431 $ ; v1-neutral 0,0070 $ et 0,1244 $ ; v1.1-bis 0,0092 $ et 0,2067 $. En plus : C1 0,0067 $, tests `@Tag("model")` et enregistrements WireMock et agent, moins de 0,01 $.

**Autres chiffres refaits sur le code anglais** : PIT de `tool-choice` 198 mutants tués sur 207, 96 % (`pit-tool-choice.txt`) ; contrôle AOT sur la JVM (`aot-jvm.txt`) ; conformité 78 vertes, 29 rouges, toutes attendues, mêmes vérifications en échec qu'en MODERN (`conformance.txt`, `conformance-failures.txt`) ; diapo 9 refaite (`diapo9-description-changee.txt`) ; R4 rouge sans le bean (`r4-red-without-bean.txt`).

**Ce que ça ne prouve pas** : un passage par case et N = 5. Les écarts de Haiku (−3, −1, −4) ne disent pas que l'anglais compte en général ; ils disent que, sur ce banc, la demande du supporter malade traduite n'est plus tenue à 4 sur 5 par Haiku sur le catalogue d'origine.
