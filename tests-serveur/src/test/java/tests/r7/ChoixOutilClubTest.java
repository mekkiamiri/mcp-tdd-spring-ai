package tests.r7;

import static io.github.mekkiamiri.toolchoice.assertj.ChoiceAssertions.assertThat;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvFileSource;
import org.springframework.boot.test.context.SpringBootTest;

import exemple.club.ServeurMcpApplication;
import io.github.mekkiamiri.toolchoice.junit.Agent;
import io.github.mekkiamiri.toolchoice.junit.ToolChoice;
import tests.commun.Club;

@SpringBootTest(classes = ServeurMcpApplication.class, webEnvironment = SpringBootTest.WebEnvironment.DEFINED_PORT,
        properties = { "server.port=47421", "catalogue.version=${club.catalogue:v1}" })
@ToolChoice(server = "http://localhost:47421/mcp", system = Club.SYSTEME)
public class ChoixOutilClubTest {

    @Test
    void le_supporter_malade_est_rembourse(Agent agent) {
        assertThat(agent.request(Club.DEMANDE))
                .calls("rembourser_billet")
                .withArgument("numero_billet", "B-2026-0042")
                .atLeast(4).outOf(5);
    }

    @ParameterizedTest(name = "{1} : {0}")
    @CsvFileSource(resources = "/demandes.tsv", delimiter = '\t')
    void chaque_demande_du_banc_choisit_l_outil_attendu(String demande, String outil, Agent agent) {
        assertThat(agent.request(demande)).calls(outil).atLeast(4).outOf(5);
    }
}
