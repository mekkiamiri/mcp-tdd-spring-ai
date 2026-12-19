package tests.r10;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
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

import exemple.club.ServeurMcpApplication;

@SpringBootTest(classes = ServeurMcpApplication.class)
@AutoConfigureMockMvc
class AudienceParDefautTest {

    @Autowired
    MockMvc mvc;

    @DynamicPropertySource
    static void configurationDeDemarrage(DynamicPropertyRegistry proprietes) {
        proprietes.add("club.securite.active", () -> "true");
        proprietes.add("club.securite.ressource", () -> Jetons.RESSOURCE);
        proprietes.add("club.securite.emetteur", () -> Jetons.EMETTEUR);
        proprietes.add("spring.security.oauth2.resourceserver.jwt.audiences", () -> "");
    }

    @Test
    void piege_sans_la_ligne_audiences_un_jeton_emis_pour_un_autre_service_passe() throws Exception {
        mvc.perform(post("/mcp").contentType(MediaType.APPLICATION_JSON)
                .header("Accept", "application/json, text/event-stream")
                .header("Authorization", "Bearer " + Jetons.jeton(Jetons.EMETTEUR, "https://api.boutique.club.test",
                        "billets:rembourser", Instant.now().plusSeconds(600)))
                .content(SecuriteOAuth2Test.REMBOURSER))
                .andExpect(status().isOk());
    }
}
