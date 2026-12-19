package tests.r4;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

import exemple.club.ServeurMcpApplication;

@SpringBootTest(classes = ServeurMcpApplication.class)
@AutoConfigureMockMvc
class ProtectionDnsRebindingTest {

    static final String DECOUVERTE = """
            {"jsonrpc":"2.0","id":1,"method":"server/discover","params":{"_meta":{\
            "io.modelcontextprotocol/protocolVersion":"2026-07-28",\
            "io.modelcontextprotocol/clientInfo":{"name":"tests-serveur","version":"0.1.0"},\
            "io.modelcontextprotocol/clientCapabilities":{}}}}""";

    @Autowired
    MockMvc mvc;

    ResultActions decouvrir(String hote, String origine) throws Exception {
        var requete = post("/mcp").contentType(MediaType.APPLICATION_JSON)
                .header("Accept", "application/json, text/event-stream").header("Mcp-Method", "server/discover")
                .header("MCP-Protocol-Version", "2026-07-28").header("Host", hote).content(DECOUVERTE);
        if (origine != null) {
            requete.header("Origin", origine);
        }
        return mvc.perform(requete);
    }

    @Test
    void une_page_locale_avec_host_et_origin_localhost_est_servie() throws Exception {
        decouvrir("localhost:47691", "http://localhost:47691").andExpect(status().isOk());
        decouvrir("127.0.0.1:47691", "http://127.0.0.1:47691").andExpect(status().isOk());
    }

    @Test
    void un_client_sans_origin_comme_un_agent_en_ligne_de_commande_est_servi() throws Exception {
        decouvrir("localhost:8080", null).andExpect(status().isOk());
    }

    @Test
    void une_page_d_un_autre_site_qui_vise_le_serveur_local_est_refusee() throws Exception {
        decouvrir("localhost:47691", "http://evil.example.com").andExpect(status().isForbidden());
    }

    @Test
    void un_nom_de_domaine_rebinde_vers_127_0_0_1_est_refuse_par_le_host() throws Exception {
        decouvrir("evil.example.com", "http://evil.example.com").andExpect(status().is4xxClientError());
        decouvrir("evil.example.com", null).andExpect(status().is4xxClientError());
    }
}
