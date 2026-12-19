package tests.r10;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.hasItems;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.Instant;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

import exemple.club.ServeurMcpApplication;

@SpringBootTest(classes = ServeurMcpApplication.class)
@AutoConfigureMockMvc
class SecuriteOAuth2Test {

    static final String REMBOURSER = """
            {"jsonrpc":"2.0","id":1,"method":"tools/call",\
            "params":{"name":"rembourser_billet","arguments":{"numero_billet":"B-2026-0042"},"_meta":{\
            "io.modelcontextprotocol/protocolVersion":"2026-07-28",\
            "io.modelcontextprotocol/clientInfo":{"name":"tests-serveur","version":"0.1.0"},\
            "io.modelcontextprotocol/clientCapabilities":{}}}}""";

    static MockHttpServletRequestBuilder rembourser() {
        return post("/mcp").contentType(MediaType.APPLICATION_JSON).header("Accept", "application/json, text/event-stream")
                .header("Mcp-Method", "tools/call").header("Mcp-Name", "rembourser_billet")
                .header("MCP-Protocol-Version", "2026-07-28").header("Host", "localhost").content(REMBOURSER);
    }

    @Autowired
    MockMvc mvc;

    @DynamicPropertySource
    static void securite(DynamicPropertyRegistry proprietes) {
        proprietes.add("club.securite.active", () -> "true");
        proprietes.add("club.securite.ressource", () -> Jetons.RESSOURCE);
        proprietes.add("club.securite.emetteur", () -> Jetons.EMETTEUR);
    }

    ResultActions appeler(String jeton) throws Exception {
        var requete = rembourser();
        if (jeton != null) {
            requete.header("Authorization", "Bearer " + jeton);
        }
        return mvc.perform(requete);
    }

    @Test
    void s1_sans_jeton_401_et_www_authenticate_donne_l_adresse_des_metadonnees() throws Exception {
        appeler(null).andExpect(status().isUnauthorized())
                .andExpect(header().string("WWW-Authenticate", containsString("resource_metadata=")));
    }

    @Test
    void s2_un_jeton_expire_est_refuse() throws Exception {
        appeler(Jetons.jeton(Jetons.EMETTEUR, Jetons.RESSOURCE, "billets:rembourser", Instant.now().minusSeconds(3600)))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void s3_un_jeton_emis_pour_un_autre_service_est_refuse() throws Exception {
        appeler(Jetons.jeton(Jetons.EMETTEUR, "https://api.boutique.club.test", "billets:rembourser",
                Instant.now().plusSeconds(600))).andExpect(status().isUnauthorized());
    }

    @Test
    void s4_un_jeton_d_un_autre_emetteur_est_refuse() throws Exception {
        appeler(Jetons.jeton("http://emetteur.pirate.test", Jetons.RESSOURCE, "billets:rembourser",
                Instant.now().plusSeconds(600))).andExpect(status().isUnauthorized());
    }

    @Test
    void s5_un_scope_manquant_pour_l_outil_donne_403() throws Exception {
        appeler(Jetons.valide("billets:lire")).andExpect(status().isForbidden())
                .andExpect(header().string("WWW-Authenticate", containsString("insufficient_scope")));
    }

    @Test
    void s6_un_jeton_valide_avec_le_bon_scope_rembourse() throws Exception {
        appeler(Jetons.valide("billets:rembourser")).andExpect(status().isOk());
    }

    @Test
    void s7_un_jeton_emis_pour_un_autre_serveur_mcp_est_refuse() throws Exception {
        appeler(Jetons.jeton(Jetons.EMETTEUR, "http://localhost:9999/mcp", "billets:rembourser",
                Instant.now().plusSeconds(600))).andExpect(status().isUnauthorized());
    }

    @Test
    void s8_les_metadonnees_de_la_ressource_protegee_listent_ressource_emetteur_et_scopes() throws Exception {
        mvc.perform(get("/.well-known/oauth-protected-resource")).andExpect(status().isOk())
                .andExpect(jsonPath("$.resource").value(Jetons.RESSOURCE))
                .andExpect(jsonPath("$.authorization_servers[0]").value(Jetons.EMETTEUR))
                .andExpect(jsonPath("$.scopes_supported", hasItems("billets:lire", "billets:rembourser", "billets:echanger")));
    }
}
