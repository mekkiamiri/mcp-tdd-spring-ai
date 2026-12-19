package io.github.mekkiamiri.choixoutil.mcp;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import io.github.mekkiamiri.choixoutil.domaine.OutilDecrit;
import io.modelcontextprotocol.modern.McpSchema;
import io.modelcontextprotocol.modern.client.McpClient;
import io.modelcontextprotocol.modern.client.McpSyncClient;
import io.modelcontextprotocol.modern.client.transport.HttpClientMcpTransport;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

class ServeurTemoinTest {

    static final JsonMapper JSON = JsonMapper.builder().build();
    static final String CATALOGUE = """
            {"tools":[
              {"name":"rembourser_billet","description":"Rembourse un billet acheté.",
               "inputSchema":{"type":"object","required":["numero_billet"],
                 "properties":{"numero_billet":{"type":"string","description":"Numéro du billet."}}}},
              {"name":"chercher_match","description":"Cherche les matchs.","inputSchema":{"type":"object"}}
            ]}""";

    ServeurTemoin temoin;
    HttpClient http = HttpClient.newHttpClient();

    @BeforeEach
    void demarrer() {
        temoin = ServeurTemoin.demarrer(JSON.readTree(CATALOGUE));
    }

    @AfterEach
    void arreter() {
        temoin.close();
    }

    @Test
    void le_temoin_sert_le_meme_catalogue() {
        LecteurCatalogue lecteur = new LecteurCatalogue(temoin.url());
        assertThat(lecteur.toolsList().path("tools")).isEqualTo(JSON.readTree(CATALOGUE).path("tools"));
        List<OutilDecrit> outils = lecteur.outils();
        assertThat(outils).extracting(OutilDecrit::nom).containsExactly("rembourser_billet", "chercher_match");
        assertThat(outils.getFirst().description()).isEqualTo("Rembourse un billet acheté.");
        assertThat(outils.getFirst().schema()).isEqualTo("{\"properties\":{\"numero_billet\":{\"description\":"
                + "\"Numéro du billet.\",\"type\":\"string\"}},\"required\":[\"numero_billet\"],\"type\":\"object\"}");
    }

    @Test
    void tools_call_est_refuse_et_compte() throws Exception {
        JsonNode reponse = poster("tools/call", """
                {"jsonrpc":"2.0","id":7,"method":"tools/call","params":{"name":"rembourser_billet","arguments":{"numero_billet":"B-1"}}}""");
        assertThat(reponse.path("id").asInt()).isEqualTo(7);
        assertThat(reponse.path("result").path("isError").asBoolean()).isTrue();
        assertThat(reponse.path("result").path("content").get(0).path("text").asString()).contains("exécution refusée");
        assertThat(temoin.appelsOutil()).isEqualTo(1);
        assertThat(temoin.outilsAppeles()).containsExactly("rembourser_billet");
    }

    @Test
    void server_discover_annonce_la_spec_2026_07_28_et_les_outils() throws Exception {
        JsonNode reponse = poster("server/discover", """
                {"jsonrpc":"2.0","id":"d","method":"server/discover","params":{}}""");
        assertThat(reponse.path("id").asString()).isEqualTo("d");
        assertThat(reponse.path("result").path("supportedVersions").get(0).asString()).isEqualTo("2026-07-28");
        assertThat(reponse.path("result").path("capabilities").has("tools")).isTrue();
        assertThat(reponse.path("result").path("_meta").path("io.modelcontextprotocol/serverInfo").path("name")
                .asString()).isEqualTo("choix-outil-temoin");
    }

    @Test
    void initialize_et_ping_n_existent_plus_et_sont_des_methodes_inconnues() throws Exception {
        assertThat(poster("initialize", "{\"jsonrpc\":\"2.0\",\"id\":1,\"method\":\"initialize\",\"params\":{}}")
                .path("error").path("code").asInt()).isEqualTo(-32601);
        JsonNode inconnue = poster("ping", "{\"jsonrpc\":\"2.0\",\"id\":2,\"method\":\"ping\"}");
        assertThat(inconnue.path("error").path("code").asInt()).isEqualTo(-32601);
        assertThat(temoin.appelsOutil()).isZero();
    }

    @Test
    void une_requete_sans_les_en_tetes_mcp_est_refusee_comme_par_un_vrai_serveur() throws Exception {
        HttpResponse<String> sansEnTete = http.send(requete()
                .POST(HttpRequest.BodyPublishers.ofString("{\"jsonrpc\":\"2.0\",\"id\":1,\"method\":\"tools/list\"}"))
                .build(), HttpResponse.BodyHandlers.ofString());
        assertThat(sansEnTete.statusCode()).isEqualTo(400);
        assertThat(JSON.readTree(sansEnTete.body()).path("error").path("code").asInt()).isEqualTo(-32020);
    }

    @Test
    void tools_list_rend_un_resultat_complet_sans_cache() throws Exception {
        JsonNode resultat = poster("tools/list", "{\"jsonrpc\":\"2.0\",\"id\":3,\"method\":\"tools/list\"}")
                .path("result");
        assertThat(resultat.path("tools")).isEqualTo(JSON.readTree(CATALOGUE).path("tools"));
        assertThat(resultat.path("resultType").asString()).isEqualTo("complete");
        assertThat(resultat.path("ttlMs").asInt()).isZero();
        assertThat(resultat.path("cacheScope").asString()).isEqualTo("private");
    }

    @Test
    void le_client_moderne_du_sdk_liste_les_outils_et_son_appel_est_refuse() {
        McpSyncClient client = McpClient.sync(HttpClientMcpTransport.builder(temoin.url()).build()).build();

        assertThat(client.listTools().list().tools()).extracting(McpSchema.Tool::name)
                .containsExactly("rembourser_billet", "chercher_match");
        McpSchema.CallToolResult resultat = client.tool("rembourser_billet").arguments(Map.of("numero_billet", "B-1"))
                .call();
        assertThat(resultat.isError()).isTrue();
        assertThat(((McpSchema.TextContent) resultat.content().getFirst()).text()).contains("exécution refusée");
        assertThat(temoin.outilsAppeles()).containsExactly("rembourser_billet");
    }

    @Test
    void une_notification_recoit_202_sans_corps_et_get_est_refuse() throws Exception {
        HttpResponse<String> notification = http.send(requete("notifications/cancelled")
                .POST(HttpRequest.BodyPublishers.ofString("{\"jsonrpc\":\"2.0\",\"method\":\"notifications/cancelled\"}"))
                .build(), HttpResponse.BodyHandlers.ofString());
        assertThat(notification.statusCode()).isEqualTo(202);
        assertThat(notification.body()).isEmpty();
        HttpResponse<String> get = http.send(requete().GET().build(), HttpResponse.BodyHandlers.ofString());
        assertThat(get.statusCode()).isEqualTo(405);
    }

    @Test
    void apres_arret_le_temoin_ne_repond_plus() {
        temoin.close();
        assertThatThrownBy(() -> poster("tools/list", "{\"jsonrpc\":\"2.0\",\"id\":1,\"method\":\"tools/list\"}")).isInstanceOf(IOException.class);
    }

    @Test
    void l_url_pointe_sur_le_point_mcp_en_local() {
        assertThat(temoin.url().toString()).matches("http://127\\.0\\.0\\.1:\\d+/mcp");
    }

    JsonNode poster(String methode, String corps) throws IOException, InterruptedException {
        HttpResponse<String> reponse = http.send(requete(methode).POST(HttpRequest.BodyPublishers.ofString(corps)).build(),
                HttpResponse.BodyHandlers.ofString());
        assertThat(reponse.statusCode()).isEqualTo(200);
        assertThat(reponse.headers().firstValue("Content-Type")).hasValue("application/json");
        return JSON.readTree(reponse.body());
    }

    HttpRequest.Builder requete(String methode) {
        return requete().header("Mcp-Method", methode).header("MCP-Protocol-Version", "2026-07-28");
    }

    HttpRequest.Builder requete() {
        return HttpRequest.newBuilder(temoin.url()).header("Content-Type", "application/json")
                .header("Accept", "application/json, text/event-stream");
    }
}
