# Faire un serveur MCP en TDD avec Spring AI

**C'est quoi** : la marche à suivre pour développer un serveur MCP comme un service Spring Boot ordinaire, une exigence à la fois : le test rouge d'abord, puis le code qui le rend vert.

**Objectif** : qu'un développeur Spring sache, pour chaque exigence, quel test écrire, avec quel outil, et où le lancer (poste, PR, nuit).

**Pourquoi** : un serveur MCP a deux clients. Le code Java appelle les outils ; le modèle lit leurs descriptions. Les tests habituels ne couvrent que le premier.

**Comment** : treize étapes, R1 à R13. Chaque étape cite le code réel du dépôt.

**Exemple concret** : le serveur de billetterie du club, ses outils `chercher_match`, `rembourser_billet` et `echanger_billet`, et la demande « Je suis malade, je ne viendrai pas samedi. Billet B-2026-0042. ».

## Où lancer quoi

| Lieu | Commande | Modèle | Coût |
|---|---|---|---|
| poste et PR | `./mvnw verify` | aucun (tests `@Tag("modele")` exclus par `excludedGroups`) | 0 $ |
| PR | `conformite/lancer.sh` | aucun | 0 $ |
| nuit, ou changement du catalogue | `./mvnw test -pl tests-serveur,agent -Dexclus=aucun -Dgroups=modele -Dsurefire.failIfNoSpecifiedTests=false` | Haiku par défaut | environ 0,005 $ |

Le réglage est dans le pom parent :

```xml
<exclus>modele</exclus>
...
<plugin>
  <groupId>org.apache.maven.plugins</groupId>
  <artifactId>maven-surefire-plugin</artifactId>
  <configuration>
    <excludedGroups>${exclus}</excludedGroups>
  </configuration>
</plugin>
```

## Étape 0 : le serveur qui démarre vraiment

Avant la première exigence, vérifier que le jar empaqueté démarre. Dans le dépôt d'étude, `spring-ai-mcp` était en portée `test` : tous les tests passaient, mais `java -jar` tombait sur `NoClassDefFoundError: org/springframework/ai/mcp/customizer/McpServerCustomizer`.

`serveur-club/pom.xml` :

```xml
<dependency>
  <groupId>org.springframework.ai</groupId>
  <artifactId>spring-ai-starter-mcp-server-webmvc</artifactId>
</dependency>
<dependency>
  <groupId>org.springframework.ai</groupId>
  <artifactId>spring-ai-mcp</artifactId>
</dependency>
```

`serveur-club/src/main/resources/application.properties` :

```properties
spring.ai.mcp.server.protocol=STATELESS
spring.ai.mcp.server.name=billetterie
catalogue.version=v1
```

Où : `./mvnw package -DskipTests -pl serveur-club && java -jar serveur-club/target/serveur-club-0.1.0-SNAPSHOT-exec.jar`. En CI : job `natif` de `pr.yml` (image native et test de fumée).

## R1 : la logique de chaque outil

**Rouge** : `rembourser_billet` doit rembourser une fois, puis refuser.

```java
@Test
void rembourser_un_billet_achete_le_rembourse_une_seule_fois() {
    Billetterie billetterie = new Billetterie();
    billetterie.acheter(BILLET);
    ServiceOutils outils = new ServiceOutils(VersionCatalogue.V1, billetterie);

    Reponse premiere = outils.appeler("rembourser_billet", Map.of("numero_billet", BILLET));
    Reponse seconde = outils.appeler("rembourser_billet", Map.of("numero_billet", BILLET));

    assertThat(premiere).isEqualTo(new Reponse(false, "Billet B-2026-0042 remboursé."));
    assertThat(seconde).isEqualTo(new Reponse(true, "Billet B-2026-0042 déjà remboursé."));
}
```

**Vert** : `Billetterie.rembourser` et `ServiceOutils.appeler` (Java ordinaire, rien de MCP).

**Outil** : JUnit 5 et AssertJ, fournis par `spring-boot-starter-test`. **Où** : `./mvnw verify`, `tests.r1.BilletterieTest`.

## R2 : l'outil apparaît dans `tools/list`

**Rouge** : `rembourser_billet` doit être listé, avec `numero_billet` obligatoire.

```java
@SpringBootTest(classes = ServeurMcpApplication.class, webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT,
        properties = "catalogue.version=v1")
class EnregistrementTest {

    @LocalServerPort
    int port;

    McpSyncClient client;

    @BeforeEach
    void connecter() {
        client = McpClient.sync(HttpClientStreamableHttpTransport.builder("http://localhost:" + port).build()).build();
        client.initialize();
    }

    @Test
    void rembourser_billet_est_enregistre_avec_numero_billet_obligatoire() {
        McpSchema.Tool outil = client.listTools().tools().stream()
                .filter(t -> t.name().equals("rembourser_billet")).findFirst().orElseThrow();

        assertThat(outil.description()).contains("ne peut plus venir au match");
        assertThat(outil.inputSchema()).extractingByKey("properties").asInstanceOf(InstanceOfAssertFactories.MAP)
                .containsKey("numero_billet");
        assertThat(outil.inputSchema()).containsEntry("required", List.of("numero_billet"));
    }
}
```

**Vert** : un bean `List<SyncToolSpecification>` dans `OutilsMcp`, que Spring AI enregistre seul.

**Outil** : `@SpringBootTest` + `McpSyncClient` du SDK Java MCP 2.2. Dans le SDK 2.2, `inputSchema()` est une `Map` : d'où `extractingByKey`. **Où** : `./mvnw verify`, `tests.r2.EnregistrementTest`.

## R3 : l'appel par le protocole

**Rouge** : un numéro manquant doit rendre une erreur MCP lisible, pas une exception Java.

```java
@Test
void un_numero_manquant_rend_une_erreur_mcp_propre() {
    McpSchema.CallToolResult resultat = client.callTool(new McpSchema.CallToolRequest("rembourser_billet", Map.of()));

    assertThat(resultat.isError()).isTrue();
    assertThat(((McpSchema.TextContent) resultat.content().getFirst()).text()).contains("numero_billet");
}

@Test
void un_outil_inconnu_rend_une_erreur_json_rpc() {
    assertThatThrownBy(() -> client.callTool(new McpSchema.CallToolRequest("annuler_saison", Map.of())))
            .isInstanceOf(McpError.class);
}
```

**Vert** : `ServiceOutils` vérifie les champs requis (`"Champ requis manquant : " + champ.nom() + "."`) et `OutilsMcp` rend `CallToolResult.builder().isError(reponse.erreur())`. Le SDK ne valide pas le schéma : c'est au code du serveur de le faire.

**Où** : `./mvnw verify`, `tests.r3.AppelTest`.

## R4 : la conformité au protocole

**Rouge** : la suite officielle doit passer, sauf les échecs connus.

```bash
npx --yes @modelcontextprotocol/conformance@0.2.0 server --url "http://localhost:$PORT/mcp" \
  --spec-version 2025-11-25 --timeout 10000 --expected-failures attendus.yml
```

**Vert** : `conformite/attendus.yml` liste les 24 échecs du 19/12/2026. 22 viennent des outils de démonstration de la suite ; `dns-rebinding-protection` est un vrai écart (Spring AI ne vérifie ni `Host` ni `Origin` sur le transport sans état), `server-sse-multiple-streams` un avertissement lié à l'absence de session. Tout échec nouveau fait rougir.

**Outil** : absent de Spring et du SDK publié ; suite npm. **Où** : `conformite/lancer.sh`, job `conformite` de `pr.yml`.

## R5 : le catalogue figé

**Rouge** : changer une description doit faire rougir la PR.

```java
@Test
void tools_list_du_catalogue_servi_est_le_catalogue_approuve() throws Exception {
    JsonNode recu = toolsList(Club.catalogue());
    Files.createDirectories(RECU.getParent());
    Files.writeString(RECU, JSON.writerWithDefaultPrettyPrinter().writeValueAsString(recu) + "\n");

    assertThat(recu).as("tools/list diffère du catalogue approuvé : comparer %s et %s, puis copier si le changement "
            + "est voulu", RECU, APPROUVE).isEqualTo(JSON.readTree(APPROUVE.toFile()));
}

@ParameterizedTest(name = "{0}")
@ValueSource(strings = { "v1.1", "v2", "v3", "v1-neutre", "v1.1-bis", "v1.1-discret", "v4" })
void toute_autre_version_differe_du_catalogue_approuve(String version) {
    assertThat(toolsList(version)).isNotEqualTo(JSON.readTree(APPROUVE.toFile()));
}
```

**Vert** : `tests-serveur/src/test/resources/catalogue-approuve.json`, copié depuis `target/catalogue-recu.json` quand le changement est voulu. La PR montre alors le diff de la description : c'est là qu'un relecteur voit la phrase de FAQ.

**Outil** : `listTools()` + Jackson. ApprovalTests.Java ou selfie font le même travail. **Où** : `./mvnw verify`, `tests.r5.ApprobationToolsListTest`.

## R6 : le choix d'outil par un vrai modèle

**Rouge** : Haiku doit choisir `rembourser_billet` avec le bon numéro, **sans** que le serveur exécute l'outil.

```java
@Test
void le_modele_choisit_rembourser_billet_sans_l_executer() {
    AnthropicChatModel modele = Club.modele(client, Club.modele());

    ChatResponse reponse = modele.call(new Prompt(List.of(new SystemMessage(Club.SYSTEME), new UserMessage(Club.DEMANDE))));

    List<AssistantMessage.ToolCall> appels = reponse.getResult().getOutput().getToolCalls();
    assertThat(appels).extracting(AssistantMessage.ToolCall::name).containsExactly("rembourser_billet");
    assertThat(appels.getFirst().arguments()).contains("\"numero_billet\"").contains("B-2026-0042");
    assertThat(compteur.appelsOutil()).isZero();
}
```

avec, dans `tests.commun.Club` :

```java
public static AnthropicChatModel modele(McpSyncClient client, String nom) {
    return AnthropicChatModel.builder().options(AnthropicChatOptions.builder().model(nom).maxTokens(1024)
            .toolCallbacks(new SyncMcpToolCallbackProvider(client).getToolCallbacks()).build()).build();
}
```

**Vert** : la description v1 de `rembourser_billet`. Sur v3 (FAQ recopiée), le test rougit : Haiku répond en texte.

**Outil** : Spring AI 2.x, `ChatModel.call` n'exécute plus les outils. **Où** : `-Dgroups=modele`, la nuit. Le 19/12/2026 : vert, 828 jetons en entrée, 136 en sortie.

## R7 : N essais, un seuil

**Rouge** : au moins 4 bons choix sur 5.

```java
List<String> choix = IntStream.range(0, ESSAIS)
        .mapToObj(i -> modele.call(prompt).getResult().getOutput().getToolCalls().stream()
                .map(AssistantMessage.ToolCall::name).findFirst().orElse("aucun"))
        .toList();

assertThat(choix.stream().filter("rembourser_billet"::equals).count()).as("bons choix sur %d : %s", ESSAIS, choix)
        .isGreaterThanOrEqualTo(SEUIL);
```

Sur un banc de demandes, l'extension `choix-outil` écrit la même chose en une ligne :

```java
@SpringBootTest(classes = ServeurMcpApplication.class, webEnvironment = SpringBootTest.WebEnvironment.DEFINED_PORT,
        properties = { "server.port=47421", "catalogue.version=${club.catalogue:v1}" })
@ChoixOutil(serveur = "http://localhost:47421/mcp", systeme = Club.SYSTEME)
public class ChoixOutilClubTest {

    @Test
    void le_supporter_malade_est_rembourse(Agent agent) {
        assertThat(agent.demande(Club.DEMANDE))
                .appelle("rembourser_billet")
                .avecArgument("numero_billet", "B-2026-0042")
                .auMoins(4).sur(5);
    }

    @ParameterizedTest(name = "{1} : {0}")
    @CsvFileSource(resources = "/demandes.tsv", delimiter = '\t')
    void chaque_demande_du_banc_choisit_l_outil_attendu(String demande, String outil, Agent agent) {
        assertThat(agent.demande(demande)).appelle(outil).auMoins(4).sur(5);
    }
}
```

**Outil** : une boucle et AssertJ (`StatistiqueTest`), Dokimos `Experiment.runs(5)` (`StatistiqueDokimosTest`), ou `choix-outil`. **Où** : réel la nuit (`-Dgroups=modele`) ; rejeu en PR (étape suivante). Enregistrer le banc : `-Dchoix.mode=enregistrement`.

## R8 : le rejeu gratuit, qui se périme

**Rouge** : en PR, le banc doit se rejouer sans modèle, et rougir si le catalogue a changé.

```java
@Test
void en_v1_les_11_choix_enregistres_sont_rejoues_sans_modele() {
    try (ConfigurableApplicationContext serveur = Club.demarrer("v1")) {
        Events evenements = rejouer(serveur);

        evenements.assertStatistics(s -> s.started(11).succeeded(11));
        assertThat(serveur.getBean(CompteurAppels.class).appelsOutil()).isZero();
    }
}

@ParameterizedTest(name = "{0}")
@ValueSource(strings = { "v3", "v1-neutre", "v1.1-bis" })
void tout_changement_du_catalogue_rend_la_cassette_perimee(String version) {
    try (ConfigurableApplicationContext serveur = Club.demarrer(version)) {
        Events evenements = rejouer(serveur);

        evenements.assertStatistics(s -> s.started(11).failed(11));
        evenements.assertThatEvents().haveExactly(1, event(test("le_supporter_malade_est_rembourse"),
                finishedWithFailure(message(m -> m.startsWith("cassette périmée pour « Je suis malade")))));
    }
}
```

`rejouer` lance `ChoixOutilClubTest` par `EngineTestKit` avec `choix.mode=rejeu` et un moteur qui interdit tout appel au modèle (`MoteurInterdit`).

**Vert** : la cassette `choix/ChoixOutilClubTest.json` garde, pour chaque demande, l'empreinte de `tools/list`. Si l'empreinte du serveur diffère, l'échec dit « cassette périmée », pas « 404 ».

**Variante WireMock** (`RejeuWireMockTest`) : `AnthropicChatOptions.baseUrl(cassette.baseUrl())`. Deux pièges testés :

```java
@Test
void piege_avec_le_reglage_par_defaut_de_wiremock_l_outil_appat_passe_en_silence() {
    assertThat(rejouer("v1.1-bis", true)).extracting(AssistantMessage.ToolCall::name)
            .containsExactly("rembourser_billet");
}
```

et la cassette garde les en-têtes de réponse de la passerelle (dépense, budget) : `nettoyer` ne laisse que `Content-Type`. L'enregistrement écrit dans `target/wiremock-enregistrement`, jamais dans `src/` ; on relit, puis on copie.

**Outil** : absent de Spring (le client Anthropic passe par OkHttp, pas par `RestClient`). **Où** : `./mvnw verify`, job `rejeu` de `pr.yml` (clés vidées).

## R9 : le modèle de production

**Rouge** : chaque modèle de production doit tenir le seuil.

```java
@ParameterizedTest(name = "{0}")
@MethodSource("modeles")
void chaque_modele_de_production_rembourse_le_supporter_malade_4_fois_sur_5(String nomModele) {
    McpSyncClient client = Club.client("http://localhost:" + port);
    AnthropicChatModel modele = Club.modele(client, nomModele);
    ...
}
```

**Vert** : la liste vient de `-Dmodeles=claude-haiku-5-5,...`. Dans le dépôt d'étude, Haiku prend l'outil appât de v1.1-bis 35 fois sur 35, Sonnet jamais : tester seulement avec le gros modèle cache la casse.

**Où** : `-Dgroups=modele`, variable de dépôt `MODELES` dans `nuit.yml`.

## R10 : la sécurité OAuth2

**Rouge** : un jeton émis pour un autre service doit être refusé.

```java
@Test
void s3_un_jeton_emis_pour_un_autre_service_est_refuse() throws Exception {
    appeler(Jetons.jeton(Jetons.EMETTEUR, "https://api.boutique.club.test", "billets:rembourser",
            Instant.now().plusSeconds(600))).andExpect(status().isUnauthorized());
}

@Test
void s5_un_scope_manquant_pour_l_outil_donne_403() throws Exception {
    appeler(Jetons.valide("billets:lire")).andExpect(status().isForbidden())
            .andExpect(header().string("WWW-Authenticate", containsString("insufficient_scope")));
}
```

L'émetteur de test est un WireMock qui sert `/.well-known/openid-configuration` et la clé publique (`Jetons.serveurAutorisation`) : la configuration de production (`issuer-uri` + `audiences`) est testée telle quelle.

**Vert** :

```properties
spring.security.oauth2.resourceserver.jwt.issuer-uri=${club.securite.emetteur}
spring.security.oauth2.resourceserver.jwt.audiences=${club.securite.ressource}
```

plus `SecuriteConfig` (Protected Resource Metadata de Spring Security 7) et `FiltreScopeOutil` (scope par outil, lu dans le corps `tools/call`).

**Le piège** : sans la ligne `audiences`, le jeton de la boutique passe (`AudienceParDefautTest`, vert parce qu'il attend 200).

**Outil** : Spring Security 7 pour l'audience et les métadonnées ; le scope par outil est à écrire (ou `mcp-security`). **Où** : `./mvnw verify`.

## R11 : la trajectoire de l'agent

**Rouge 1, un nœud seul** :

```java
@Test
void le_noeud_outils_execute_l_appel_demande_et_l_ajoute_a_la_trajectoire() throws Exception {
    List<String> recus = new ArrayList<>();
    NoeudOutils noeud = new NoeudOutils(List.of(new OutilFactice("chercher_match", "M-09 dimanche 16h", recus)));
    EtatAgent etat = new EtatAgent(Map.of(EtatAgent.A_EXECUTER,
            List.of(new AppelDemande("c1", "chercher_match", ARGUMENTS))));

    Map<String, Object> miseAJour = noeud.apply(etat);

    assertThat(recus).containsExactly(ARGUMENTS);
    assertThat(miseAJour).containsEntry(EtatAgent.APPELS,
            List.of(new Appel("c1", "chercher_match", ARGUMENTS, "M-09 dimanche 16h")));
}
```

**Rouge 2, le graphe avec un modèle scripté et le vrai serveur MCP** :

```java
ScriptedChatModel modele = new ScriptedChatModel()
        .replyWithToolCall("chercher_match", "{\"competition\":\"championnat\"}")
        .replyWithToolCall("echanger_billet", "{\"numero_billet\":\"B-2026-0042\",\"match_cible\":\"M-09\"}")
        .reply("Votre billet est échangé contre le match de dimanche.");
...
EtatAgent fin = graphe.invoke(Map.of(EtatAgent.DEMANDE, DEMANDE), config).orElseThrow();

assertThat(fin.trajectoire()).containsExactly("chercher_match", "echanger_billet");
assertThat(serveur.appelsOutil()).isEqualTo(2);
```

**Vert** : `AgentEchange` (graphe `modele` → `outils` → `modele` … → fin), compilé avec

```java
.compile(CompileConfig.builder().checkpointSaver(memoire).releaseThread(false).build());
```

sans `releaseThread(false)`, `getStateHistory` rend une liste vide.

**Rouge 3, la cassette** (`RejeuAgentTest`) : le modèle scripté ne voit pas la requête HTTP. Le bogue « outils perdus à la fusion des options » est resté vert avec lui ; seule la cassette a rougi. Correctif dans `NoeudModele` :

```java
if (modele.getOptions() instanceof ToolCallingChatOptions defaut) {
    return defaut.mutate().toolCallbacks(outils).build();
}
```

**Rouge 4, l'éval** (`EvalHaikuTest`, `@Tag("modele")`) : 5 essais, seuil 4, budget de jetons par essai.

**Outils** : LangGraph4j 1.9.14, `spring-ai-agent-test` 0.8.1 (incubateur), WireMock 3.13.1. **Où** : `./mvnw verify` (nœud, graphe, cassette) ; la nuit (éval).

## R12 : le coût des tests

**Rouge** : un appel réel doit coûter moins d'un millième de dollar, et le rejeu rien.

```java
@Test
void un_choix_d_outil_reel_coute_moins_d_un_millieme_de_dollar() {
    McpSyncClient client = Club.client("http://localhost:" + port);

    ChatResponse reponse = Club.modele(client, Club.modele())
            .call(new Prompt(List.of(new SystemMessage(Club.SYSTEME), new UserMessage(Club.DEMANDE))));

    Usage usage = reponse.getMetadata().getUsage();
    double cout = Tarif.pour(Club.modele()).cout(usage.getPromptTokens(), usage.getCompletionTokens());
    assertThat(cout).isPositive().isLessThan(PLAFOND_PAR_APPEL);
}
```

**Vert** : `Tarif` (choix-outil) porte le prix par million de jetons. Mesuré le 19/12/2026 : 0,000149 $.

**Où** : `CoutTest` dans `./mvnw verify` (calcul) ; `CoutReelTest` la nuit.

## R13 : la MCP App

Pas dans ce dépôt. webforJ (`@McpApp`, sur Spring AI) publie une MCP App en Java ; pour l'afficher et la tester, sa propre doc passe par MCPJam (`npx @mcpjam/inspector`) ou un hôte réel. Ce qu'on peut tester sans hôte, avec `McpSyncClient` : `_meta.ui.resourceUri` dans `tools/list` et le HTML rendu par `resources/read`.

## Règles du dépôt

- Code sans commentaire : le nom du test dit l'exigence.
- Un paquet par exigence dans `tests-serveur` (`tests.r1` à `tests.r12`).
- Aucun secret écrit : `ANTHROPIC_BASE_URL`, `ANTHROPIC_AUTH_TOKEN` ou `ANTHROPIC_API_KEY` viennent de l'environnement.
- Toute cassette se relit avant commit : en-têtes de réponse réduits à `Content-Type`.
