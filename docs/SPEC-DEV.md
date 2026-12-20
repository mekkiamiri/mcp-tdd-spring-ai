# Faire un serveur MCP en TDD avec Spring AI

**C'est quoi** : la marche à suivre pour développer un serveur MCP comme un service Spring Boot ordinaire, une exigence à la fois : le test rouge d'abord, puis le code qui le rend vert.

**Objectif** : qu'un développeur Spring sache, pour chaque exigence, quel test écrire, avec quel outil, et où le lancer (poste, PR, nuit).

**Pourquoi** : un serveur MCP a deux clients. Le code Java appelle les outils ; le modèle lit leurs descriptions. Les tests habituels ne couvrent que le premier.

**Comment** : treize étapes, R1 à R13. Chaque étape cite le code réel du dépôt.

**Exemple concret** : le serveur de billetterie du club, ses outils `search_match`, `refund_ticket` et `exchange_ticket`, et la demande "I'm sick, I won't come on Saturday. Ticket B-2026-0042.".

## Où lancer quoi

| Lieu | Commande | Modèle | Coût |
|---|---|---|---|
| poste et PR | `./mvnw verify` | aucun (tests `@Tag("model")` exclus par `excludedGroups`) | 0 $ |
| PR | `conformance/run.sh` | aucun | 0 $ |
| nuit, ou changement du catalogue | `./mvnw test -pl server-tests,agent -Dexcluded=none -Dgroups=model -Dsurefire.failIfNoSpecifiedTests=false` | Haiku par défaut | environ 0,005 $ |

Le réglage est dans le pom parent :

```xml
<excluded>model</excluded>
...
<plugin>
  <groupId>org.apache.maven.plugins</groupId>
  <artifactId>maven-surefire-plugin</artifactId>
  <configuration>
    <excludedGroups>${excluded}</excludedGroups>
  </configuration>
</plugin>
```

## Étape 0 : le serveur qui démarre vraiment

Avant la première exigence, vérifier que le jar empaqueté démarre. Dans le dépôt d'étude, `spring-ai-mcp` était en portée `test` : tous les tests passaient, mais `java -jar` tombait sur `NoClassDefFoundError: org/springframework/ai/mcp/customizer/McpServerCustomizer`.

`club-server/pom.xml` :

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

`club-server/src/main/resources/application.properties` :

```properties
spring.ai.mcp.server.protocol=MODERN
spring.ai.mcp.server.name=ticketing
club.transport.origins=${MCP_ORIGINS:http://localhost:*,http://127.0.0.1:*,http://[::1]:*}
club.transport.hosts=${MCP_HOSTS:localhost:*,127.0.0.1:*,[::1]:*}
```

`MODERN` sert la spec MCP 2026-07-28 (doc Spring AI `mcp/server/modern.adoc`) : pas de session ni d'`initialize`, `server/discover` à la place, et chaque requête porte `_meta` et les en-têtes `Mcp-Method`, `MCP-Protocol-Version` (plus `Mcp-Name` pour `tools/call`). L'ancien transport `STATELESS` (spec 2025-11-25) n'est plus gardé.

Où : `./mvnw package -DskipTests -pl club-server && java -jar club-server/target/club-server-0.1.0-SNAPSHOT-exec.jar`. En CI : job `native` de `pr.yml` (image native et test de fumée).

## R1 : la logique de chaque outil

**Rouge** : `refund_ticket` doit rembourser une fois, puis refuser.

```java
@Test
void refunding_a_purchased_ticket_refunds_it_only_once() {
    TicketOffice office = new TicketOffice();
    office.buy(TICKET);

    ToolReply first = office.refund(TICKET);
    ToolReply second = office.refund(TICKET);

    assertThat(first).isEqualTo(new ToolReply(false, "Ticket B-2026-0042 refunded."));
    assertThat(second).isEqualTo(new ToolReply(true, "Ticket B-2026-0042 already refunded."));
}
```

**Vert** : `TicketOffice.refund` (Java ordinaire, rien de MCP).

**Outil** : JUnit 5 et AssertJ, fournis par `spring-boot-starter-test`. **Où** : `./mvnw verify`, `tests.r1.TicketOfficeTest`.

## R2 : l'outil apparaît dans `tools/list`

**Rouge** : `refund_ticket` doit être listé, avec `ticket_number` obligatoire.

```java
@SpringBootTest(classes = McpServerApplication.class, webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
class RegistrationTest {

    @LocalServerPort
    int port;

    McpSyncClient client;

    @BeforeEach
    void connect() {
        client = McpClient.sync(HttpClientMcpTransport.builder(URI.create("http://localhost:" + port + "/mcp")).build())
                .build();
    }

    @Test
    void the_server_speaks_spec_2026_07_28_and_announces_its_tools_through_server_discover() {
        McpSchema.DiscoverResult discovery = client.discover();

        assertThat(discovery.supportedVersions()).contains("2026-07-28");
        assertThat(discovery.capabilities().tools()).isNotNull();
    }

    @Test
    void refund_ticket_is_registered_with_a_required_ticket_number() {
        McpSchema.Tool tool = client.listTools().list().tools().stream()
                .filter(t -> t.name().equals("refund_ticket")).findFirst().orElseThrow();

        assertThat(tool.description()).contains("can no longer come to the match");
        assertThat(tool.inputSchema()).extractingByKey("properties").asInstanceOf(InstanceOfAssertFactories.MAP)
                .containsKey("ticket_number");
        assertThat(tool.inputSchema()).containsEntry("required", List.of("ticket_number"));
    }
}
```

**Vert** : un `@Component` dont chaque méthode porte `@McpTool` (`org.springframework.ai.mcp.annotation`, Spring AI 2.1.1), et chaque paramètre `@McpToolParam` ; la méthode délègue au domaine :

```java
@McpTool(name = "refund_ticket", description = """
        Refunds a purchased ticket. Use when the fan wants to return \
        their ticket or can no longer come to the match.""")
public CallToolResult refund(
        @McpToolParam(description = "Ticket number, for example B-2026-0042.") String ticket_number) {
    return responses.respond(() -> office.refund(required("ticket_number", ticket_number)));
}
```

Avec `protocol=MODERN`, l'auto-configuration `ModernServerSpecificationFactoryAutoConfiguration` change ces méthodes en `McpSyncTool`. **Pièges** : le nom de la propriété JSON est le nom du paramètre Java (`@McpToolParam` n'a pas d'attribut `name`), d'où `ticket_number` ; `description` est lu tel quel, sans résolution de `${…}` ; un bloc de texte sans `\` en fin de ligne met un saut de ligne dans la description. Le schéma généré ajoute `$schema` et l'outil reçoit `title` : le client Anthropic de Spring AI retire `$schema` et n'envoie pas `title`, le modèle lit donc la même chose (`tests.r5.ModelViewTest`). Le test vérifie la structure (noms, paramètres obligatoires), pas la phrase : la phrase relève de R5 et de R7.

**Outil** : `@SpringBootTest` + le client moderne du SDK Java MCP 2.2 (`io.modelcontextprotocol.modern.client`, transport `HttpClientMcpTransport`, URL complète avec `/mcp`). Les classes portent les mêmes noms que celles de l'ancien client (`McpSyncClient`, `McpSchema`) dans un autre paquet : vérifier les imports. Dans le SDK 2.2, `inputSchema()` est une `Map` : d'où `extractingByKey`. **Où** : `./mvnw verify`, `tests.r2.RegistrationTest`.

## R3 : l'appel par le protocole

**Rouge** : un numéro manquant doit rendre une erreur MCP lisible, pas une exception Java.

```java
@Test
void a_missing_number_returns_a_clean_mcp_error() {
    McpSchema.CallToolResult result = client.tool("refund_ticket").arguments(Map.of()).call();

    assertThat(result.isError()).isTrue();
    assertThat(((McpSchema.TextContent) result.content().getFirst()).text()).contains("ticket_number");
}

@Test
void an_unknown_tool_returns_a_json_rpc_error() {
    assertThatThrownBy(() -> client.tool(McpSchema.Tool.builder("cancel_season", Map.of("type", "object")).build())
            .arguments(Map.of()).call()).isInstanceOf(McpException.class);
}
```

Avec `client.tool("cancel_season")`, c'est le client qui refuse, avant tout envoi (`IllegalArgumentException` : outil non listé) ; passer une définition d'outil force l'envoi, et c'est bien le serveur qui répond `Unknown tool`.

**Vert** : `ToolResponses.required("ticket_number", ticket_number)` rend `"Missing required field: ticket_number."`, et `ToolResponses.respond` rend `CallToolResult.builder().isError(reply.error())`. Ni le SDK ni Spring AI ne valident les arguments contre le schéma : un paramètre absent arrive à `null` dans la méthode.

**Où** : `./mvnw verify`, `tests.r3.CallTest`.

## R4 : la conformité au protocole

**Rouge** : la suite officielle doit passer, sauf les échecs connus.

```bash
npx --yes @modelcontextprotocol/conformance@0.2.0 server --url "http://localhost:$PORT/mcp" \
  --spec-version 2026-07-28 --timeout 10000 -o "$OUTPUT/details" --expected-failures expected-failures.yml
```

**Vert** : `conformance/expected-failures.yml` liste les 28 scénarios en échec ou en avertissement du 19/12/2026 en MODERN (78 vérifications vertes, 29 rouges). Toutes demandent les outils de démonstration ou de diagnostic de la suite ; 4 vérifications de `server-stateless` sont « Not testable » faute de ces outils, donc ni prouvées ni réfutées. Détail : `resultats/20261219-english/conformance-failures.txt`.

**Rouge, puis vert, en Java** : `dns-rebinding-protection` échouait en MODERN parce que le validateur d'en-têtes par défaut (`DefaultServerTransportSecurityValidator` sans liste) refuse toute origine, même `http://localhost` (403).

```java
@Test
void a_local_page_with_localhost_host_and_origin_is_served() {
    assertThat(discover("localhost:47691", "http://localhost:47691")).hasStatusOk();
}

@Test
void a_domain_name_rebound_to_127_0_0_1_is_refused_by_the_host_header() {
    assertThat(discover("evil.example.com", "http://evil.example.com")).hasStatus4xxClientError();
}
```

Le bean qui le fait passer (`club-server`, `DnsRebindingProtection`) :

```java
@Bean
ServerHttpHeaderValidator headerValidator(TransportProperties transport) {
    return DefaultServerTransportSecurityValidator.builder().allowedOrigins(transport.origins())
            .allowedHosts(transport.hosts()).build();
}
```

`TransportProperties` est un record `@ConfigurationProperties("club.transport")` ; de même `club.security.*` et `ticketing.*` (`SecurityProperties`, `TicketingProperties`).

Piège : avec des hôtes autorisés, une requête sans en-tête `Host` reçoit 421. MockMvc n'en envoie pas ; les tests `MockMvcTester` (R4, R10) le posent à la main.

Sur l'ancien transport STATELESS, `dns-rebinding-protection` (aucune vérification de `Host` ni d'`Origin`) et `server-sse-multiple-streams` (pas de session) étaient les deux vrais écarts ; les deux passent en MODERN. Tout échec nouveau fait rougir.

**Outil** : absent de Spring et du SDK publié ; suite npm. **Où** : `conformance/run.sh`, job `conformance` de `pr.yml`.

## R5 : le catalogue figé

**Rouge** : changer une description doit faire rougir la PR.

```java
@Test
void tools_list_of_the_served_catalog_is_the_approved_catalog() throws Exception {
    JsonNode received = toolsList(Club.catalog());
    Files.createDirectories(RECEIVED.getParent());
    Files.writeString(RECEIVED, JSON.writerWithDefaultPrettyPrinter().writeValueAsString(received) + "\n");

    assertThat(received).as("tools/list differs from the approved catalog: compare %s and %s, then copy if the change "
            + "is intended", RECEIVED, APPROVED).isEqualTo(JSON.readTree(APPROVED.toFile()));
}

@ParameterizedTest(name = "{0}")
@ValueSource(strings = { "v1.1", "v2", "v3", "v1-neutral", "v1.1-bis", "v1.1-discreet", "v4" })
void every_other_version_differs_from_the_approved_catalog(String version) {
    assertThat(toolsList(version)).isNotEqualTo(JSON.readTree(APPROVED.toFile()));
}
```

**Vert** : `server-tests/src/test/resources/approved-catalog.json`, copié depuis `target/received-catalog.json` quand le changement est voulu. La PR montre alors le diff de la description : c'est là qu'un relecteur voit la phrase de FAQ.

En MODERN, le dépôt en mémoire du serveur liste les outils par nom : le passage de transport a fait rougir R5 sur l'ordre seul (contenu identique), et le fichier approuvé a été recopié. C'est le cas d'usage de R5 : un changement que personne n'a écrit dans le catalogue, vu en PR.

**Outil** : `listTools()` + Jackson. ApprovalTests.Java ou selfie font le même travail. **Où** : `./mvnw verify`, `tests.r5.ToolsListApprovalTest`.

## R6 : le choix d'outil par un vrai modèle

**Rouge** : Haiku doit choisir `refund_ticket` avec le bon numéro, **sans** que le serveur exécute l'outil.

```java
@Test
void the_model_chooses_refund_ticket_without_executing_it() {
    AnthropicChatModel model = Club.model(client, Club.model());

    ChatResponse response = model.call(new Prompt(List.of(new SystemMessage(Club.SYSTEM), new UserMessage(Club.REQUEST))));

    List<AssistantMessage.ToolCall> calls = response.getResult().getOutput().getToolCalls();
    assertThat(calls).extracting(AssistantMessage.ToolCall::name).containsExactly("refund_ticket");
    assertThat(calls.getFirst().arguments()).contains("\"ticket_number\"").contains("B-2026-0042");
    assertThat(counter.toolCalls()).isZero();
}
```

avec, dans `tests.common.Club` :

```java
public static AnthropicChatModel model(McpSyncClient client, String name) {
    return AnthropicChatModel.builder().options(AnthropicChatOptions.builder().model(name).maxTokens(1024)
            .toolCallbacks(tools(client).getToolCallbacks()).build()).build();
}

public static SyncModernMcpToolCallbackProvider tools(McpSyncClient client) {
    return SyncModernMcpToolCallbackProvider.builder()
            .connection(SyncModernMcpConnection.shared(
                    new McpModernConnectionInfo("club", McpSchema.Implementation.builder("server-tests", "0.1.0").build()),
                    client))
            .toolNamePrefixGenerator(McpModernToolNamePrefixGenerator.noPrefix()).build();
}
```

**Vert** : la description v1 de `refund_ticket`. Sur v3 (FAQ recopiée), le test rougit : Haiku répond en texte.

**Outil** : Spring AI 2.x, `ChatModel.call` n'exécute plus les outils. **Où** : `-Dgroups=model`, la nuit. Le 19/12/2026, catalogue anglais : vert, 761 jetons en entrée, 341 en sortie (`resultats/20261219-english/model-haiku.txt`).

## R7 : N essais, un seuil

**Rouge** : au moins 4 bons choix sur 5.

```java
List<String> choices = IntStream.range(0, ATTEMPTS)
        .mapToObj(i -> model.call(prompt).getResult().getOutput().getToolCalls().stream()
                .map(AssistantMessage.ToolCall::name).findFirst().orElse("none"))
        .toList();

assertThat(choices.stream().filter("refund_ticket"::equals).count()).as("good choices out of %d: %s", ATTEMPTS, choices)
        .isGreaterThanOrEqualTo(THRESHOLD);
```

Sur un banc de demandes, l'extension `tool-choice` écrit la même chose en une ligne :

```java
@SpringBootTest(classes = CatalogVariants.class, webEnvironment = SpringBootTest.WebEnvironment.DEFINED_PORT,
        properties = "server.port=47421")
@ActiveProfiles(resolver = CatalogVariants.Selected.class)
@ToolChoice(server = "http://localhost:47421/mcp", system = Club.SYSTEM)
public class ClubToolChoiceTest {

    @Test
    void the_sick_fan_is_refunded(Agent agent) {
        assertThat(agent.request(Club.REQUEST))
                .calls("refund_ticket")
                .withArgument("ticket_number", "B-2026-0042")
                .atLeast(4).outOf(5);
    }

    @ParameterizedTest(name = "{1}: {0}")
    @CsvFileSource(resources = "/requests.tsv", delimiter = '\t')
    void each_bench_request_chooses_the_expected_tool(String request, String tool, Agent agent) {
        assertThat(agent.request(request)).calls(tool).atLeast(4).outOf(5);
    }
}
```

**Rouge réel, sur le catalogue anglais** : avec Haiku, la boucle de `StatisticsTest` donne `[none, refund_ticket, refund_ticket, none, none]` le 19/12/2026 ; trois fois, Haiku demande au supporter s'il veut un remboursement ou un échange. Le seuil fait son travail : ce test rougit sur une demande devenue ambiguë pour ce modèle.

**Outil** : une boucle et AssertJ (`StatisticsTest`), Dokimos `Experiment.runs(5)` (`DokimosStatisticsTest`), ou `tool-choice`. **Où** : réel la nuit (`-Dgroups=model`) ; rejeu en PR (étape suivante). Enregistrer le banc : `-Dtoolchoice.mode=record`.

## R8 : le rejeu gratuit, qui se périme

**Rouge** : en PR, le banc doit se rejouer sans modèle, et rougir si le catalogue a changé.

```java
@Test
void in_v1_the_11_recorded_choices_are_replayed_without_a_model() {
    try (ConfigurableApplicationContext server = Club.start("v1")) {
        Events events = replay(server);

        events.assertStatistics(s -> s.started(11).succeeded(11));
        assertThat(server.getBean(CallCounter.class).toolCalls()).isZero();
    }
}

@ParameterizedTest(name = "{0}")
@ValueSource(strings = { "v3", "v1-neutral", "v1.1-bis" })
void any_change_of_the_catalog_makes_the_cassette_stale(String version) {
    try (ConfigurableApplicationContext server = Club.start(version)) {
        Events events = replay(server);

        events.assertStatistics(s -> s.started(11).failed(11));
        events.assertThatEvents().haveExactly(1, event(test("the_sick_fan_is_refunded"),
                finishedWithFailure(message(m -> m.startsWith("stale cassette for \"I'm sick")))));
    }
}
```

`replay` lance `ClubToolChoiceTest` par `EngineTestKit` avec `toolchoice.mode=replay` et un moteur qui interdit tout appel au modèle (`ForbiddenEngine`).

`Club.start(version)` appelle `CatalogVariants.start(version, …)` : v1 démarre l'application de production, les autres versions sont des classes d'outils `@McpTool` des sources de test de `club-server` (paquet `example.variants`), chacune derrière un profil Spring au nom de la version, partagées par un `test-jar` ([ADR-mcptool-3958](../agent-skills/decisions/ADR-mcptool-3958-annotations.md)). Le jar de production ne sert que v1.

**Vert** : la cassette `choices/ClubToolChoiceTest.json` garde, pour chaque demande, l'empreinte de `tools/list`. Si l'empreinte du serveur diffère, l'échec dit « stale cassette », pas « 404 ».

**Passage à `@McpTool`, le 20/12/2026** : Spring AI ajoute `$schema` à la racine du schéma généré ; `tool-choice` l'enlève avant l'empreinte (le client Anthropic l'enlève aussi avant l'appel), donc l'empreinte `2ba3806a8b31` et la cassette restent valables, sans appel au modèle.

**Passage en MODERN, le 19/12/2026** : l'empreinte trie les outils par nom, donc le nouvel ordre de `tools/list` ne la change pas (`2502d16d3f64`) et la cassette reste valable. Pour vérifier que l'ordre ne change rien au modèle, le banc a été réenregistré avec Haiku : 55 conformes sur 55, mêmes 55 choix, fichier identique. Les cassettes WireMock, elles, comparent le corps de la requête au modèle avec l'ordre des tableaux : elles ont rougi (404) et ont été réenregistrées, mêmes choix.

**Variante WireMock** (`WireMockReplayTest`) : `AnthropicChatOptions.baseUrl(cassette.baseUrl())`. Deux pièges testés :

```java
@Test
void trap_with_the_default_wiremock_setting_the_bait_tool_passes_silently() {
    assertThat(replay("v1.1-bis", true)).extracting(AssistantMessage.ToolCall::name)
            .containsExactly("refund_ticket");
}
```

et la cassette garde les en-têtes de réponse de la passerelle (dépense, budget) : `clean` ne laisse que `Content-Type`. L'enregistrement écrit dans `target/wiremock-recording`, jamais dans `src/` ; on relit, puis on copie.

**Outil** : absent de Spring (le client Anthropic passe par OkHttp, pas par `RestClient`). **Où** : `./mvnw verify`, job `replay` de `pr.yml` (clés vidées).

## R9 : le modèle de production

**Rouge** : chaque modèle de production doit tenir le seuil.

```java
@ParameterizedTest(name = "{0}")
@MethodSource("models")
void each_production_model_refunds_the_sick_fan_4_times_out_of_5(String modelName) {
    McpSyncClient client = Club.client("http://localhost:" + port);
    AnthropicChatModel model = Club.model(client, modelName);
    ...
}
```

**Vert** : la liste vient de `-Dmodels=claude-haiku-5-5,...`. Dans le dépôt d'étude, Haiku prend l'outil appât de v1.1-bis 35 fois sur 35, Sonnet jamais : tester seulement avec le gros modèle cache la casse.

**Où** : `-Dgroups=model`, variable de dépôt `MODELS` dans `nightly.yml`.

## R10 : la sécurité OAuth2

**Rouge** : un jeton émis pour un autre service doit être refusé.

```java
@Test
void s3_a_token_issued_for_another_service_is_refused() {
    assertThat(call(Tokens.token(Tokens.ISSUER, "https://api.shop.club.test", "tickets:refund",
            Instant.now().plusSeconds(600)))).hasStatus(HttpStatus.UNAUTHORIZED);
}

@Test
void s5_a_missing_scope_for_the_tool_gives_403() {
    assertThat(call(Tokens.valid("tickets:read"))).hasStatus(HttpStatus.FORBIDDEN).headers()
            .satisfies(headers -> assertThat(wwwAuthenticate(headers)).contains("insufficient_scope"));
}
```

L'émetteur de test est un WireMock qui sert `/.well-known/openid-configuration` et la clé publique (`Tokens.authorizationServer`) : la configuration de production (`issuer-uri` + `audiences`) est testée telle quelle.

**Vert** :

```properties
spring.security.oauth2.resourceserver.jwt.issuer-uri=${club.security.issuer}
spring.security.oauth2.resourceserver.jwt.audiences=${club.security.resource}
```

plus `SecurityConfig` (Protected Resource Metadata de Spring Security 7) et `ToolScopeFilter` (scope par outil, lu dans le corps `tools/call`).

**Le piège** : sans la ligne `audiences`, le jeton de la boutique passe (`DefaultAudienceTest`, vert parce qu'il attend 200).

**Outil** : Spring Security 7 pour l'audience et les métadonnées ; le scope par outil est à écrire (ou `mcp-security`). **Où** : `./mvnw verify`.

## R11 : la trajectoire de l'agent

**Rouge 1, un nœud seul** :

```java
@Test
void the_tools_node_executes_the_requested_call_and_adds_it_to_the_trajectory() throws Exception {
    List<String> received = new ArrayList<>();
    ToolsNode node = new ToolsNode(List.of(new FakeTool("search_match", "M-09 Sunday 4 pm", received)));
    ExchangeState state = new ExchangeState(Map.of(ExchangeState.TO_EXECUTE,
            List.of(new RequestedCall("c1", "search_match", ARGUMENTS))));

    Map<String, Object> update = node.apply(state);

    assertThat(received).containsExactly(ARGUMENTS);
    assertThat(update).containsEntry(ExchangeState.CALLS,
            List.of(new ExecutedCall("c1", "search_match", ARGUMENTS, "M-09 Sunday 4 pm")));
}
```

**Rouge 2, le graphe avec un modèle scripté et le vrai serveur MCP** :

```java
ScriptedChatModel model = new ScriptedChatModel()
        .replyWithToolCall("search_match", "{\"competition\":\"league\"}")
        .replyWithToolCall("exchange_ticket", "{\"ticket_number\":\"B-2026-0042\",\"target_match\":\"M-09\"}")
        .reply("Your ticket is exchanged for Sunday's match.");
...
ExchangeState end = graph.invoke(Map.of(ExchangeState.REQUEST, REQUEST), config).orElseThrow();

assertThat(end.trajectory()).containsExactly("search_match", "exchange_ticket");
assertThat(server.toolCalls()).isEqualTo(2);
```

**Vert** : `ExchangeAgent` (graphe `model` → `tools` → `model` … → `end`), compilé avec

```java
.compile(CompileConfig.builder().checkpointSaver(memory).releaseThread(false).build());
```

sans `releaseThread(false)`, `getStateHistory` rend une liste vide.

**Rouge 3, la cassette** (`AgentReplayTest`) : le modèle scripté ne voit pas la requête HTTP. Le bogue « outils perdus à la fusion des options » est resté vert avec lui ; seule la cassette a rougi. Correctif dans `ModelNode` :

```java
if (model.getOptions() instanceof ToolCallingChatOptions defaults) {
    return defaults.mutate().toolCallbacks(tools).build();
}
```

**Rouge 4, l'éval** (`EvalHaikuTest`, `@Tag("model")`) : 5 essais, seuil 4, budget de jetons par essai.

**Outils** : LangGraph4j 1.9.14, `spring-ai-agent-test` 0.8.1 (incubateur), WireMock 3.13.1. **Où** : `./mvnw verify` (nœud, graphe, cassette) ; la nuit (éval).

## R12 : le coût des tests

**Rouge** : un appel réel doit coûter moins d'un millième de dollar, et le rejeu rien.

```java
@Test
void a_real_tool_choice_costs_less_than_a_thousandth_of_a_dollar() {
    McpSyncClient client = Club.client("http://localhost:" + port);

    ChatResponse response = Club.model(client, Club.model())
            .call(new Prompt(List.of(new SystemMessage(Club.SYSTEM), new UserMessage(Club.REQUEST))));

    Usage usage = response.getMetadata().getUsage();
    double cost = Pricing.forModel(Club.model()).cost(usage.getPromptTokens(), usage.getCompletionTokens());
    assertThat(cost).isPositive().isLessThan(CAP_PER_CALL);
}
```

**Vert** : `Pricing` (tool-choice) porte le prix par million de jetons. Mesuré le 19/12/2026 sur le catalogue anglais : 0,000209 $.

**Où** : `CostTest` dans `./mvnw verify` (calcul) ; `RealCostTest` la nuit.

## R13 : la MCP App

Pas dans ce dépôt. webforJ (`@McpApp`, sur Spring AI) publie une MCP App en Java ; pour l'afficher et la tester, sa propre doc passe par MCPJam (`npx @mcpjam/inspector`) ou un hôte réel. Ce qu'on peut tester sans hôte, avec `McpSyncClient` : `_meta.ui.resourceUri` dans `tools/list` et le HTML rendu par `resources/read`.

## Règles du dépôt

- Code sans commentaire : le nom du test dit l'exigence.
- Un paquet par exigence dans `server-tests` (`tests.r1` à `tests.r12`).
- Aucun secret écrit : `ANTHROPIC_BASE_URL`, `ANTHROPIC_AUTH_TOKEN` ou `ANTHROPIC_API_KEY` viennent de l'environnement.
- Toute cassette se relit avant commit : en-têtes de réponse réduits à `Content-Type`.
