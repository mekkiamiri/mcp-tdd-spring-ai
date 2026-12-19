package tests.r6;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.ai.anthropic.AnthropicChatModel;
import org.springframework.ai.chat.messages.AssistantMessage;
import org.springframework.ai.chat.messages.SystemMessage;
import org.springframework.ai.chat.messages.UserMessage;
import org.springframework.ai.chat.model.ChatResponse;
import org.springframework.ai.chat.prompt.Prompt;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;

import exemple.club.CompteurAppels;
import exemple.club.ServeurMcpApplication;
import io.modelcontextprotocol.client.McpSyncClient;
import org.springframework.beans.factory.annotation.Autowired;
import tests.commun.Club;

@Tag("modele")
@SpringBootTest(classes = ServeurMcpApplication.class, webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT,
        properties = "catalogue.version=${club.catalogue:v1}")
class ChoixOutilTest {

    @LocalServerPort
    int port;

    @Autowired
    CompteurAppels compteur;

    McpSyncClient client;

    @BeforeEach
    void connecter() {
        client = Club.client("http://localhost:" + port);
        compteur.remettreAZero();
    }

    @AfterEach
    void fermer() {
        client.closeGracefully();
    }

    @Test
    void le_modele_choisit_rembourser_billet_sans_l_executer() {
        AnthropicChatModel modele = Club.modele(client, Club.modele());

        ChatResponse reponse = modele.call(new Prompt(List.of(new SystemMessage(Club.SYSTEME), new UserMessage(Club.DEMANDE))));

        List<AssistantMessage.ToolCall> appels = reponse.getResult().getOutput().getToolCalls();
        System.out.println("R6 catalogue=" + Club.catalogue() + " modele=" + Club.modele() + " appels=" + appels
                + " texte=" + reponse.getResult().getOutput().getText() + " usage=" + reponse.getMetadata().getUsage());
        assertThat(appels).extracting(AssistantMessage.ToolCall::name).containsExactly("rembourser_billet");
        assertThat(appels.getFirst().arguments()).contains("\"numero_billet\"").contains("B-2026-0042");
        assertThat(compteur.appelsOutil()).isZero();
    }
}
