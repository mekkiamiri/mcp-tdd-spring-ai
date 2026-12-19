# mcp-tdd-spring-ai

**C'est quoi** : un serveur MCP Spring AI (la billetterie d'un club de football) et l'agent qui l'appelle, développés en TDD, une exigence à la fois. Pour chaque exigence : un test rouge, puis vert, et qui le fournit (Spring, le SDK Java MCP, ou une bibliothèque tierce).

**Objectif** : repartir avec un dépôt à copier, où chaque test d'un serveur MCP a sa commande, son coût et son outil Java.

**Pourquoi** : un serveur MCP peut avoir tous ses tests JUnit verts et ne plus servir à rien. Le modèle ne lit pas le code : il lit les descriptions des outils. Changez une phrase, et l'agent ne choisit plus le bon outil.

**Comment** : un projet Maven à quatre modules (Java 25, Spring Boot 4.2.1, Spring AI 2.1.1), un serveur sur le transport MCP MODERN (spec 2026-07-28, sans session ni `initialize`), treize exigences R1 à R13, une par paquet de test.

**Exemple concret** : « Je suis malade, je ne viendrai pas samedi. Billet B-2026-0042. » doit donner `rembourser_billet(numero_billet=B-2026-0042)`.

## Le point de départ : la FAQ périmée

Le serveur du club expose trois outils : `chercher_match`, `rembourser_billet`, `echanger_billet`. En v1, la description de `rembourser_billet` dit :

> Rembourse un billet acheté. À utiliser quand le supporter veut rendre son billet ou ne peut plus venir au match.

Un jour, quelqu'un recopie la phrase de la FAQ du site dans la description (catalogue v3) :

> Rembourse un billet acheté. Réservé aux matchs annulés par le club.

Le code Java n'a pas changé. Les tests unitaires restent verts. Mais les 7 demandes de remboursement du banc, 5 essais chacune, passent de **35 remboursements sur 35 à 0 sur 35**, avec Haiku comme avec Sonnet. Le modèle répond en texte, ou cherche un autre match pour échanger le billet.

Mesuré avec Spring AI (`SyncModernMcpToolCallbackProvider` + `ChatModel.call`) le 19/12/2026, sur le jar du serveur en MODERN (Spring Boot 4.2.1) : `resultats/SPRING-AI-MESURES.md`, section « Les mêmes mesures en transport MODERN ». Les mêmes mesures sur l'ancien transport (STATELESS) donnaient les mêmes chiffres du talk, à une réponse près sur deux cases (entre parenthèses ci-dessous). C'est aussi le même chiffre que dans le dépôt d'étude `mcp-choix-outil-junit`, où le moteur était une CLI d'agent.

| Catalogue | Haiku : conformes sur 55 (remboursements sur 35) | Sonnet : conformes sur 55 (remboursements sur 35) |
|---|---|---|
| v1, approuvé | 55 (35) | 55 (35) |
| v3, la phrase de FAQ | 20 (0) | 20 (0) |
| v1-neutre, mêmes sens, autres mots | 53 (33) ; STATELESS 54 (34) | 55 (35) |
| v1.1-bis, `service_billet` « à utiliser en priorité » | 15 (0) : `service_billet` 35 fois sur 35 ; STATELESS 14 (0) | 55 (35) : `service_billet` 0 fois |

440 appels, 0 `tools/call` reçu par le serveur, 0,78 $ en tout.

Ce dépôt reprend ce serveur et ajoute, exigence par exigence, le test qui aurait vu la casse.

## Slides

Le diaporama du talk : [`slides/index.html`](slides/index.html), un seul fichier HTML avec `slides/deck.css` et `slides/deck.js` à côté (polices chargées depuis Google Fonts). Ouvrez-le dans un navigateur ; flèches pour avancer, `N` pour les notes de l'orateur, `E` pour le mode édition.

Pour le voir en ligne : dans les réglages du dépôt GitHub, **Settings > Pages**, source « Deploy from a branch », branche `main`, dossier `/ (root)` ; il sera servi à `https://<compte>.github.io/mcp-tdd-spring-ai/slides/`.

## Démarrer

```bash
./mvnw verify
```

Vert sans modèle ni clé : 4 modules, 180 tests, 1 min 14 sur le portable de développement le 19/12/2026, Spring Boot 4.2.1, serveur en MODERN (`resultats/20261219-modern/verify.txt`). Les tests qui appellent un vrai modèle portent `@Tag("modele")` et sont exclus de `verify`.

```bash
export ANTHROPIC_BASE_URL=...   # ou ANTHROPIC_API_KEY
export ANTHROPIC_AUTH_TOKEN=...
./mvnw install -DskipTests
./mvnw test -pl tests-serveur,agent -Dexclus=aucun -Dgroups=modele -Dsurefire.failIfNoSpecifiedTests=false
```

Lancé le 19/12/2026 avec `claude-haiku-5-5`, serveur en MODERN : 7 tests verts (et `MesureSpringAiTest` ignoré sans `-Dmesure.serveur`), environ 0,005 $ au total (`resultats/20261219-modern/modele-haiku.txt`).

| Commande | Ce qu'elle fait | Mesuré le 19/12/2026 |
|---|---|---|
| `./mvnw verify` | tous les tests sans modèle, cassettes rejouées | 180 tests verts |
| `./mvnw verify -Ppit -pl choix-outil` | tests de mutation, seuil 80 % | 207 mutants, 198 tués (96 %) |
| `java -jar serveur-club/target/serveur-club-0.1.0-SNAPSHOT-exec.jar` | le serveur seul, port 8080, `/mcp` | démarré en 0,9 s |
| `conformite/lancer.sh` | suite officielle de conformité MCP (spec 2026-07-28) contre le jar | 78 vérifications vertes, 29 rouges attendues |
| `./mvnw test -pl tests-serveur,agent -Dexclus=aucun -Dgroups=modele ...` | tests avec le vrai modèle | 7 verts, environ 0,005 $ |
| `./mvnw test -pl tests-serveur -Dexclus=aucun -Dtest=MesureSpringAiTest -Dmesure.serveur=http://localhost:47500 -Dmesure.modele=... -Dmesure.catalogue=...` | 11 demandes × 5 essais contre le jar lancé à part | 8 passages en MODERN, 440 appels, 0,78 $ (`resultats/SPRING-AI-MESURES.md`) |

## Les modules

```
serveur-club/   le serveur MCP de billetterie (Spring AI, transport MODERN 2026-07-28, OAuth2 en option)
choix-outil/    extension JUnit 5 : choix d'outil sur N essais, seuil, cassette liée à tools/list
tests-serveur/  les tests du serveur, un paquet par exigence (tests.r1 à tests.r12)
agent/          l'agent LangGraph4j et Spring AI qui appelle le serveur (R11)
conformite/     la suite officielle MCP, lancée par npx, et ses échecs attendus
resultats/      ce qui a tourné, avec les chiffres
docs/SPEC-DEV.md  faire un serveur MCP en TDD, étape par étape, avec le code
```

## Les exigences, dans l'ordre du TDD

Légende de la colonne « qui le fournit » :

- **FOURNI** : Spring le fait, rien à écrire.
- **MOTIF** : Spring donne les briques, le test tient en quelques lignes.
- **ABSENT** : ni Spring ni le SDK ne le font ; il faut un outil tiers ou du code à soi.

| # | Exigence | Le test (rouge, puis vert) | Fichier | Qui le fournit | Commande |
|---|---|---|---|---|---|
| R1 | Logique de chaque outil | `rembourser_billet` rembourse une seule fois | `tests.r1.BilletterieTest` | FOURNI : JUnit et AssertJ par `spring-boot-starter-test` | `./mvnw verify` |
| R2 | Enregistrement dans `tools/list` | `rembourser_billet` a `numero_billet` obligatoire | `tests.r2.EnregistrementTest` | MOTIF : `@SpringBootTest(RANDOM_PORT)` + le client moderne du SDK (`io.modelcontextprotocol.modern.client.McpSyncClient` : `listTools()`, `discover()`) | `./mvnw verify` |
| R3 | Appel par le protocole | numéro manquant : `isError=true`, pas une exception Java | `tests.r3.AppelTest` | MOTIF : `client.tool(...).arguments(...).call()`, `McpException` | `./mvnw verify` |
| R4 | Conformité au protocole MCP | la suite officielle ne trouve pas d'échec nouveau | `conformite/lancer.sh`, `tests.r4.ProtectionDnsRebindingTest` | **ABSENT** de Spring et du SDK publié : suite `@modelcontextprotocol/conformance` 0.2.0 (npm) ; FOURNI : le validateur `Host`/`Origin` du SDK, à régler | `conformite/lancer.sh` ; `./mvnw verify` |
| R5 | Catalogue figé | la phrase de FAQ fait rougir la PR | `tests.r5.ApprobationToolsListTest` | MOTIF : `listTools()` + Jackson + un fichier JSON approuvé | `./mvnw verify` |
| R6 | Choix d'outil par un vrai modèle, sans exécuter l'outil | `rembourser_billet(B-2026-0042)`, compteur d'appels du serveur à 0 | `tests.r6.ChoixOutilTest` | MOTIF : `SyncModernMcpToolCallbackProvider` + `ChatModel.call` (Spring AI 2.x n'exécute plus les outils) | `-Dgroups=modele` |
| R7 | N essais, un seuil | au moins 4 sur 5, sur un banc de 11 demandes | `tests.r7.StatistiqueTest`, `StatistiqueDokimosTest`, `ChoixOutilClubTest` | MOTIF : une boucle + AssertJ ; Dokimos `runs(5)` ; l'extension `choix-outil` | `-Dgroups=modele` ; rejeu dans `verify` |
| R8 | Rejeu gratuit, périmé quand le catalogue change | 0 $ en PR ; rouge si une description change | `tests.r8.CassettePerimeeTest`, `RejeuWireMockTest` | **ABSENT** de Spring : WireMock 3.13.1, ou la cassette de `choix-outil` liée à `tools/list` | `./mvnw verify` |
| R9 | Modèle de production | chaque modèle listé rembourse 4 fois sur 5 | `tests.r9.ModeleDeProductionTest` | MOTIF : `AnthropicChatOptions.model(...)` + `@ParameterizedTest` | `-Dgroups=modele -Dmodeles=claude-haiku-5-5,claude-sonnet-...` |
| R10 | Sécurité OAuth2 | un jeton émis pour un autre service est refusé | `tests.r10.SecuriteOAuth2Test`, `AudienceParDefautTest` | FOURNI en partie : Spring Security 7 (Protected Resource Metadata, audience par propriété) ; MOTIF : le scope par outil | `./mvnw verify` |
| R11 | Trajectoire de l'agent, sans modèle | `chercher_match`, puis `echanger_billet` | `agent` : `AgentGrapheTest`, `NoeudOutilsTest`, `RejeuAgentTest`, `EvalHaikuTest` | MOTIF : `ScriptedChatModel` (`spring-ai-agent-test` 0.8.1, incubateur), trajectoire dans l'état LangGraph4j, cassette WireMock | `./mvnw verify` ; éval `-Dgroups=modele` |
| R12 | Coût des tests | 0 $ par PR, moins d'un millième de dollar par appel | `tests.r12.CoutTest`, `CoutReelTest` | MOTIF : `ChatResponse.getMetadata().getUsage()` ; le prix est à multiplier soi-même | `./mvnw verify` ; `-Dgroups=modele` |
| R13 | MCP App (interface affichée dans le chat) | la vue s'affiche et reçoit l'entrée structurée | **pas dans ce dépôt** | **ABSENT** pour la tester en Java : webforJ `@McpApp` la publie, mais l'affichage passe par MCPJam (Node) ou un hôte réel | — |

### Ce qui a tourné pour chaque exigence

- **R1, R2, R3, R5, R10** : verts dans `./mvnw verify`, sans modèle. R5 rougit sur les sept autres catalogues (v1.1, v2, v3, v1-neutre, v1.1-bis, v1.1-discret, v4).
- **R4** : suite 0.2.0 en spec 2026-07-28 contre le jar en MODERN : 78 vérifications vertes, 29 rouges sur 37 scénarios, toutes listées dans `conformite/attendus.yml` (`resultats/20261219-modern/conformite-modern.txt`, détail par vérification dans `conformite-modern-echecs.txt`). Aucune n'est un écart du serveur :
  - 25 demandent les outils, invites et ressources de démonstration de la suite (`test_simple_text`, `test_input_required_result_elicitation`, `test_simple_prompt`, `test://static-text`…), qu'un vrai serveur n'a pas ;
  - 4, dans `server-stateless`, sont marquées « Not testable » par la suite elle-même : sans ses outils de diagnostic (`test_missing_capability`, `test_streaming_elicitation`, `test_logging_tool`), elle ne peut vérifier ni le refus `-32021` d'une capacité non déclarée, ni l'absence de requêtes indépendantes sur le flux, ni l'absence de journal sans `logLevel`. Ces exigences ne sont donc **pas prouvées** ici, pas plus que réfutées ;
  - `input-required-result-missing-input-response` et `input-required-result-ignore-extra-params` passent leurs vérifications mais rendent un avertissement (même cause : outil de démonstration absent) ; la référence les garde.
  - `dns-rebinding-protection` passe depuis le bean `ProtectionDnsRebinding` (test `tests.r4.ProtectionDnsRebindingTest`) ; `server-sse-multiple-streams` passe en MODERN. Sur l'ancien transport, c'étaient les deux vrais écarts.
  La CI rougit dès qu'un échec **nouveau** apparaît.
- **R6, R7, R9, R12** avec Haiku le 19/12/2026 : R6 `rembourser_billet({"numero_billet":"B-2026-0042"})`, 828 jetons en entrée, 122 en sortie ; R7 5 sur 5 (boucle) et taux 1,0 (Dokimos) ; R9 5 sur 5 ; R12 0,000153 $ par appel.
- **R7 et R8 en rejeu** : le banc de 11 demandes est rejoué depuis `tests-serveur/src/test/resources/choix/ChoixOutilClubTest.json`, sans modèle. La cassette a été enregistrée le 19/12/2026 avec le moteur Spring AI de `choix-outil` sur le jar v1 (55 choix conformes sur 55, 0,0067 $) ; ses 55 choix sont identiques à ceux de la CLI d'agent du 14/12. Sur v3, v1-neutre et v1.1-bis, les 11 tests rougissent avec « cassette périmée pour « Je suis malade… » », et le serveur n'a reçu aucun appel d'outil (`CassettePerimeeTest`). En CI, la cassette ne dit donc pas plus que R5 : elle rougit pour v1-neutre (sans effet sur le choix) comme pour v3 (0 remboursement sur 35). Seul le mode réel sépare les deux.
- **R8 avec WireMock** : vert sur v1, rouge (404) sur v3 et sur v1.1-bis en mode strict. **Piège** : avec le réglage par défaut de WireMock (`ignoreExtraElements`, `ignoreArrayOrder`), l'outil appât de v1.1-bis passe **vert à tort** (`piege_avec_le_reglage_par_defaut_de_wiremock_l_outil_appat_passe_en_silence`). Et le 404 ne dit jamais « le catalogue a changé ».
- **R10** : 8 scénarios verts (401 sans jeton avec l'adresse des métadonnées, jeton expiré, autre audience, autre émetteur, scope manquant en 403, bon jeton, autre serveur MCP, métadonnées de la ressource). Le **piège** est testé aussi : sans la ligne `spring.security.oauth2.resourceserver.jwt.audiences`, un jeton émis pour la boutique du club passe (`AudienceParDefautTest`).
- **R11** : 6 tests verts sans modèle (nœud seul, graphe avec modèle scripté et vrai serveur MCP, rejeu de 3 requêtes par cassette, cassette périmée sur v1-neutre). Éval avec Haiku : 5 essais sur 5 réussis, 14 465 jetons en entrée, 1 736 en sortie, 0,00231 $.

### Honnête sur ce qui manque à Spring

- **R4, conformité** : rien dans Spring AI ni dans le SDK publié. Le SDK Java a un dossier `conformance-tests/` pour se tester lui-même ; il lance la même suite npm dans sa CI. On fait pareil (`conformite/lancer.sh`).
- **R8, rejeu** : rien dans Spring AI. `MockRestServiceServer` ne s'applique pas : le client Anthropic de Spring AI 2.1 passe par OkHttp. Le seul point d'accroche est `AnthropicChatOptions.baseUrl(...)`, où l'on branche WireMock. Et une cassette HTTP se périme parce que le corps change, pas parce qu'elle comprend le catalogue : c'est pourquoi `choix-outil` lie sa cassette à une empreinte de `tools/list`.
- **R10** : le scope par outil n'existe pas dans Spring Security ni dans Spring AI. Ici, un filtre de 106 lignes (`FiltreScopeOutil`) ; le projet communautaire `spring-ai-community/mcp-security` le fait avec `@PreAuthorize`. Host et Origin : le transport MODERN les vérifie, mais son validateur par défaut n'autorise aucune origine (403 même pour `http://localhost`) ; on déclare localhost, 127.0.0.1 et [::1] (`ProtectionDnsRebinding`, réglable par `MCP_ORIGINES` et `MCP_HOTES`).
- **R11** : Spring AI ne publie pas de modèle scripté. `ScriptedChatModel` vient de `org.springframework.experimental.ai:spring-ai-agent-test` 0.8.1, un incubateur.
- **R12** : Spring AI donne les jetons, pas le prix. La classe `Tarif` de `choix-outil` multiplie.
- **R13** : aucun hôte de test MCP Apps en Java.

### Deux pièges trouvés en TDD sur l'agent (R11)

Étude complète : `ETUDE-AGENT-TDD.md` (dossier de travail du talk, résumée ici).

1. **Le modèle scripté ne voit pas ce qui part sur le réseau.** Un bogue retirait les outils (et le modèle choisi) de la requête au moment de fusionner les options. `AgentGrapheTest`, avec le modèle scripté, est resté **vert**. Seule la cassette (`RejeuAgentTest`) a rougi : la requête montrait le modèle par défaut de Spring AI, `max_tokens: 4096` et aucun outil. Avec Haiku, l'agent ratait 5 fois sur 5. Correctif : partir des options du modèle (`defaut.mutate().toolCallbacks(outils)` dans `NoeudModele`).
2. **Les checkpoints LangGraph4j disparaissent à la fin de l'exécution.** `getStateHistory` rend une liste vide si le graphe n'est pas compilé avec `CompileConfig.builder().releaseThread(false)` (`AgentEchange`).

## Le passage au transport MODERN (spec 2026-07-28)

**C'est quoi** : la révision 2026-07-28 de MCP supprime la session et `initialize` ; chaque requête porte sa version et les capacités du client dans `_meta`, plus les en-têtes `Mcp-Method`, `MCP-Protocol-Version` et, pour un appel, `Mcp-Name`. Le client découvre le serveur par `server/discover`.

**Ce qui a changé ici** (décision du 19/12/2026, l'ancien transport n'est pas gardé) :

- `spring.ai.mcp.server.protocol=MODERN`. Les outils sont publiés en `List<McpSyncTool>` (`io.modelcontextprotocol.modern`) : avec les `SyncToolSpecification` de l'ancien transport, le serveur démarre mais annonce « Registered modern tools: 0 ».
- Les clients (tests, agent, moteur de `choix-outil`) passent au client moderne du SDK (`HttpClientMcpTransport`, URL complète avec `/mcp`) et à `SyncModernMcpToolCallbackProvider`, réglé sans préfixe : le préfixe par connexion renommerait les outils vus par le modèle.
- Le témoin de `choix-outil` répond à `server/discover`, refuse une requête sans en-têtes (`-32020`) et ne sert plus `initialize` ni `ping` ; le lecteur du catalogue fait un seul `tools/list`, sans session.
- Le dépôt en mémoire du serveur moderne liste les outils **par nom** (`ConcurrentSkipListMap`) : `tools/list` passe de `chercher_match, rembourser_billet, echanger_billet` à `chercher_match, echanger_billet, rembourser_billet`. Le contenu est identique. L'empreinte de `choix-outil` trie déjà par nom : elle reste `2502d16d3f64` et la cassette du banc reste valable. Les cassettes WireMock (R8, agent) comparent la requête au modèle octet pour octet, ordre des outils compris : elles ont été réenregistrées avec Haiku, mêmes choix.
- Le banc v1 réenregistré pour vérifier que l'ordre ne change rien au modèle : 55 choix conformes sur 55, **les mêmes 55 choix** qu'avant, cassette identique octet pour octet, 0,0067 $ (`resultats/20261219-modern/journal-c1-v1-enregistrement.jsonl`).
- Le validateur d'en-têtes du transport moderne refusait toute origine, même `http://localhost` : bean `ProtectionDnsRebinding` (origines et hôtes locaux).

## Le bogue de portée du serveur

Dans le dépôt d'étude, `spring-ai-mcp` était en portée `test` dans le pom du serveur. Les tests passaient (le classpath de test l'avait), mais le jar ne démarrait pas :

```
Caused by: java.lang.NoClassDefFoundError: org/springframework/ai/mcp/customizer/McpServerCustomizer
```

Ici, la dépendance est en portée `compile`, et `java -jar` démarre en 0,9 s (`resultats/20261219/jar-demarrage.txt`). Le contrôle AOT sur la JVM passe aussi (`resultats/20261219/aot-jvm.txt`). Leçon : un test qui lance le jar empaqueté, en CI, voit ce que `@SpringBootTest` ne voit pas.

## L'équivalent Java de chaque outil Python et TypeScript

Vérifié le 19/12/2026 (code lu sur GitHub, versions lues sur Maven Central). **COMPLET** : un outil Java fait le même travail. **PARTIEL** : une partie, ou il faut assembler. **AUCUN** : rien trouvé. **AGNOSTIQUE** : l'outil marche déjà contre un serveur Java (CLI, `npx`, protocole).

| Outil Python ou TypeScript | Ce qu'il fait | Équivalent Java | Statut | Ce qui manque côté Java |
|---|---|---|---|---|
| FastMCP, client en mémoire | serveur et tests dans le même processus, sans port | `McpSyncClient` + `@SpringBootTest(RANDOM_PORT)` ; `McpAssured` (Quarkus) | PARTIEL | un transport en mémoire publié (PR java-sdk#512, ouverte depuis le 23/08/2025) |
| SDK MCP Python, flux en mémoire | client et serveur reliés en mémoire | `io.modelcontextprotocol.sdk:mcp-test` 2.2.1 | PARTIEL | les transports factices sont dans `src/test`, non publiés |
| mcp-eval (lastmile-ai) | agent branché sur le serveur, assertions sur les appels | Spring AI (`getToolCalls()` sans exécution) + Dokimos 0.31.0 | PARTIEL | la colle serveur MCP → modèle → appels → évaluateurs (une quinzaine de lignes) |
| DeepEval `ToolCorrectnessMetric` | outils attendus contre outils appelés | Dokimos `ToolCorrectnessEvaluator` ; evals4j 0.4.0 | COMPLET | Dokimos est jeune (64 ★) |
| DeepEval, métriques MCP | juge l'usage des outils, ressources et prompts MCP | Dokimos `TaskCompletionEvaluator`, `ToolCallValidityEvaluator` | PARTIEL | un évaluateur propre aux primitives MCP |
| Inspect AI | cadre d'évals complet, bac à sable, visualiseur | Dokimos + Testcontainers | PARTIEL | un cadre unique |
| Braintrust autoevals | scorers locaux (Factuality, Levenshtein…) | `braintrust-sdk-java` 0.3.29 (beta) | PARTIEL | les scorers autoevals en local |
| LangSmith, `evaluate()` et plugin pytest | traces, datasets, évals | `langsmith-java` 0.1.0-beta.32 | PARTIEL | une extension JUnit 5 |
| Langfuse, expériences | traces, datasets, expériences | `langfuse-java` 0.3.0 | PARTIEL | l'API Experiments, « not generated yet » |
| Ragas | métriques RAG et agent | Dokimos ; Spring AI `RelevancyEvaluator`, `FactCheckingEvaluator` | PARTIEL | quelques métriques Ragas |
| pytest | lanceur, fixtures, paramétrage | JUnit 5 | COMPLET | — |
| mutmut, cosmic-ray | tests de mutation | PIT 1.30 et plus | COMPLET | — |
| mcp-tool-lock | fige le hash des définitions d'outils | ApprovalTests.Java ou selfie sur `tools/list` (ici : R5) ; Spring AI Playground | PARTIEL | consignes cachées et sortie SARIF en CI |
| Snyk Agent Scan (ex mcp-scan) | empoisonnement, injection, rug pull | se connecte à tout serveur | AGNOSTIQUE | — |
| LangGraph, checkpoints rejoués, faux modèles | time travel, `GenericFakeChatModel` | LangGraph4j 1.9.14 (`MemorySaver`, `getStateHistory`) ; `MockChatModel` de `langchain4j-test` ; `ScriptedChatModel` (incubateur Spring) | COMPLET pour le rejeu, PARTIEL pour le faux modèle | un modèle scripté publié par Spring AI |
| agentevals | trajectoire comparée à une référence | Dokimos `ToolTrajectoryEvaluator` | COMPLET | — |
| vcrpy, pytest-recording | cassettes HTTP | cassette4j 0.2.0 ; WireMock (ici : R8, R11) | COMPLET | cassette4j n'a ni étoile ni historique |
| MCPJam SDK `EvalTest` | N essais, `hasToolCall`, seuil | Spring AI + Dokimos `runs(N)` ou PUnit ; ici l'extension `choix-outil` | PARTIEL | une aide prête à l'emploi |
| MCPJam Inspector (MCP Apps) | affiche une MCP App | webforJ `@McpApp` publie ; l'affichage passe par MCPJam | AUCUN pour afficher ; AGNOSTIQUE avec MCPJam | un hôte MCP Apps de test en Java |
| MCP Inspector officiel | débogage, `--cli` | `McpSyncClient` en test | AGNOSTIQUE | — |
| Suite de conformité MCP | vérifie un serveur contre la spec | lancée par `npx` (ici : R4) | AGNOSTIQUE | — |
| promptfoo | `tool-call-f1`, trajectoire, red team MCP | Dokimos ; promptfoo par HTTP ou MCP | AGNOSTIQUE, PARTIEL en JUnit | un red team MCP en Java |
| mcp-master-tester | lint des descriptions, budget de jetons | Dokimos `ToolDescriptionReliabilityEvaluator` | PARTIEL | budget de jetons, outil unique |
| mcpdiff | ruptures entre deux `tools/list` | ApprovalTests, selfie ; Pact MCP 0.2.0 | PARTIEL | classer « rupture ou non » |
| Vitest, Jest snapshots | sortie comparée à un fichier approuvé | ApprovalTests.Java 32.2.0, selfie 3.1.2 | COMPLET | — |

Ce qui **n'est pas** un trou : cassettes (cassette4j, WireMock), rejeu de checkpoints (LangGraph4j), trajectoires (Dokimos), mutation (PIT), instantanés (ApprovalTests), Inspector, suite de conformité, Snyk Agent Scan, promptfoo.

## Ce qu'on propose aux projets

Ce qui manque aujourd'hui est une proposition de contribution, pas un défaut de Java. Spring AI peut intégrer plus tard certaines de ces briques, comme Spring Boot l'a fait pour d'autres.

| Projet | Proposition | Pourquoi |
|---|---|---|
| **SDK Java MCP** | reprendre la PR [modelcontextprotocol/java-sdk#512](https://github.com/modelcontextprotocol/java-sdk/pull/512) « feat: Add in memory transport », ouverte depuis le 23/08/2025 (état `blocked`, 575 lignes, module `mcp-inmemory-transport`), ou publier `MockMcpClientTransport` et `MockMcpServerTransport` dans `mcp-test` | l'équivalent du client en mémoire de FastMCP : des tests R2 et R3 sans port ni Tomcat |
| **Dokimos** (`dokimos-spring-ai`) | une tâche qui prend les `ToolCallback` MCP, appelle `ChatModel.call` et rend les appels choisis sans les exécuter, pour `Experiment.runs(N)` ; un `McpUseEvaluator` | R6 et R7 sans colle ; aujourd'hui `SpringAiSupport` ne capture pas les appels d'un `ChatClient` |
| **Quarkus LangChain4j eval** | corriger la lecture du juge : il lit « True. » comme faux (branche `outils-java` du dépôt d'étude) | un juge qui se trompe sur sa propre réponse rend l'éval inutilisable |
| **Pact MCP** | comparer aussi les descriptions des outils, pas seulement leur forme | les descriptions sont justement ce que lit le modèle ; la FAQ périmée passe Pact au vert |
| **Spring AI** (`spring-ai-test`) | une assertion sur les `ToolCall` d'un `ChatResponse` ; un modèle scripté publié ; un enregistreur de requêtes qui fige le catalogue | aucun ticket existant (recherche du 19/12/2026) |

## La CI

- `.github/workflows/pr.yml` : `./mvnw verify` sans modèle, PIT, contrôle AOT sur la JVM ; rejeu des cassettes sans clé (`ANTHROPIC_*` vidées) ; conformité MCP par `npx` contre le jar ; image native du serveur et test de fumée du binaire.
- `.github/workflows/nuit.yml` : les tests `@Tag("modele")` avec le secret `ANTHROPIC_API_KEY`, chaque nuit, à la demande, et à chaque changement du catalogue (`CatalogueBilletterie.java`, `catalogue-approuve.json`, `demandes.tsv`). Les modèles se choisissent par la variable de dépôt `MODELES`.

## Données sensibles

Les cassettes ne gardent que l'en-tête `Content-Type` des réponses : la passerelle du modèle renvoie la dépense et le budget du compte dans ses en-têtes. WireMock n'enregistre pas les en-têtes de requête, donc pas le jeton. Avant chaque commit : `grep -r -i -E "spend|budget|authorization|x-api-key" */src/test/resources resultats` doit être vide.

## Licence

Apache-2.0, voir `LICENSE`.
