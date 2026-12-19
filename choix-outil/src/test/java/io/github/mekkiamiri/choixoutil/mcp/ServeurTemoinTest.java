package io.github.mekkiamiri.choixoutil.mcp;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.util.List;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import io.github.mekkiamiri.choixoutil.domaine.OutilDecrit;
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
        assertThat(lecteur.toolsList()).isEqualTo(JSON.readTree(CATALOGUE));
        List<OutilDecrit> outils = lecteur.outils();
        assertThat(outils).extracting(OutilDecrit::nom).containsExactly("rembourser_billet", "chercher_match");
        assertThat(outils.getFirst().description()).isEqualTo("Rembourse un billet acheté.");
        assertThat(outils.getFirst().schema()).isEqualTo("{\"properties\":{\"numero_billet\":{\"description\":"
                + "\"Numéro du billet.\",\"type\":\"string\"}},\"required\":[\"numero_billet\"],\"type\":\"object\"}");
    }

    @Test
    void tools_call_est_refuse_et_compte() throws Exception {
        JsonNode reponse = poster("""
                {"jsonrpc":"2.0","id":7,"method":"tools/call","params":{"name":"rembourser_billet","arguments":{"numero_billet":"B-1"}}}""");
        assertThat(reponse.path("id").asInt()).isEqualTo(7);
        assertThat(reponse.path("result").path("isError").asBoolean()).isTrue();
        assertThat(reponse.path("result").path("content").get(0).path("text").asString()).contains("exécution refusée");
        assertThat(temoin.appelsOutil()).isEqualTo(1);
        assertThat(temoin.outilsAppeles()).containsExactly("rembourser_billet");
    }

    @Test
    void initialize_rend_la_version_demandee_et_annonce_les_outils() throws Exception {
        JsonNode reponse = poster("""
                {"jsonrpc":"2.0","id":"i","method":"initialize","params":{"protocolVersion":"2025-11-25","capabilities":{}}}""");
        assertThat(reponse.path("id").asString()).isEqualTo("i");
        assertThat(reponse.path("result").path("protocolVersion").asString()).isEqualTo("2025-11-25");
        assertThat(reponse.path("result").path("capabilities").has("tools")).isTrue();
        assertThat(reponse.path("result").path("serverInfo").path("name").asString()).isEqualTo("choix-outil-temoin");
        JsonNode sansVersion = poster("{\"jsonrpc\":\"2.0\",\"id\":1,\"method\":\"initialize\",\"params\":{}}");
        assertThat(sansVersion.path("result").path("protocolVersion").asString()).isEqualTo("2025-06-18");
    }

    @Test
    void ping_repond_et_une_methode_inconnue_est_une_erreur() throws Exception {
        assertThat(poster("{\"jsonrpc\":\"2.0\",\"id\":1,\"method\":\"ping\"}").path("result").isObject()).isTrue();
        JsonNode inconnue = poster("{\"jsonrpc\":\"2.0\",\"id\":2,\"method\":\"resources/list\"}");
        assertThat(inconnue.path("error").path("code").asInt()).isEqualTo(-32601);
        assertThat(temoin.appelsOutil()).isZero();
    }

    @Test
    void une_notification_recoit_202_sans_corps_et_get_est_refuse() throws Exception {
        HttpResponse<String> notification = http.send(requete()
                .POST(HttpRequest.BodyPublishers.ofString("{\"jsonrpc\":\"2.0\",\"method\":\"notifications/initialized\"}"))
                .build(), HttpResponse.BodyHandlers.ofString());
        assertThat(notification.statusCode()).isEqualTo(202);
        assertThat(notification.body()).isEmpty();
        HttpResponse<String> get = http.send(requete().GET().build(), HttpResponse.BodyHandlers.ofString());
        assertThat(get.statusCode()).isEqualTo(405);
    }

    @Test
    void apres_arret_le_temoin_ne_repond_plus() {
        temoin.close();
        assertThatThrownBy(() -> poster("{\"jsonrpc\":\"2.0\",\"id\":1,\"method\":\"ping\"}")).isInstanceOf(IOException.class);
    }

    @Test
    void l_url_pointe_sur_le_point_mcp_en_local() {
        assertThat(temoin.url().toString()).matches("http://127\\.0\\.0\\.1:\\d+/mcp");
    }

    JsonNode poster(String corps) throws IOException, InterruptedException {
        HttpResponse<String> reponse = http.send(requete().POST(HttpRequest.BodyPublishers.ofString(corps)).build(),
                HttpResponse.BodyHandlers.ofString());
        assertThat(reponse.statusCode()).isEqualTo(200);
        assertThat(reponse.headers().firstValue("Content-Type")).hasValue("application/json");
        return JSON.readTree(reponse.body());
    }

    HttpRequest.Builder requete() {
        return HttpRequest.newBuilder(temoin.url()).header("Content-Type", "application/json")
                .header("Accept", "application/json, text/event-stream");
    }
}
