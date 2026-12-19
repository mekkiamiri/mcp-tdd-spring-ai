package tests.r12;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.ai.chat.messages.SystemMessage;
import org.springframework.ai.chat.messages.UserMessage;
import org.springframework.ai.chat.metadata.Usage;
import org.springframework.ai.chat.model.ChatResponse;
import org.springframework.ai.chat.prompt.Prompt;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;

import exemple.club.ServeurMcpApplication;
import io.github.mekkiamiri.choixoutil.modele.Tarif;
import io.modelcontextprotocol.client.McpSyncClient;
import tests.commun.Club;

@Tag("modele")
@SpringBootTest(classes = ServeurMcpApplication.class, webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT,
        properties = "catalogue.version=${club.catalogue:v1}")
class CoutReelTest {

    static final double PLAFOND_PAR_APPEL = 0.001;

    @LocalServerPort
    int port;

    @Test
    void un_choix_d_outil_reel_coute_moins_d_un_millieme_de_dollar() {
        McpSyncClient client = Club.client("http://localhost:" + port);

        ChatResponse reponse = Club.modele(client, Club.modele())
                .call(new Prompt(List.of(new SystemMessage(Club.SYSTEME), new UserMessage(Club.DEMANDE))));

        Usage usage = reponse.getMetadata().getUsage();
        double cout = Tarif.pour(Club.modele()).cout(usage.getPromptTokens(), usage.getCompletionTokens());
        System.out.printf("R12 modele=%s entree=%d sortie=%d cout=%.6f $%n", Club.modele(), usage.getPromptTokens(),
                usage.getCompletionTokens(), cout);
        client.closeGracefully();
        assertThat(cout).isPositive().isLessThan(PLAFOND_PAR_APPEL);
    }
}
