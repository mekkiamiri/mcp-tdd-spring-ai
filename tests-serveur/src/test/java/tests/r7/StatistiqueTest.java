package tests.r7;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import java.util.stream.IntStream;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.ai.anthropic.AnthropicChatModel;
import org.springframework.ai.chat.messages.AssistantMessage;
import org.springframework.ai.chat.messages.SystemMessage;
import org.springframework.ai.chat.messages.UserMessage;
import org.springframework.ai.chat.prompt.Prompt;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;

import exemple.club.ServeurMcpApplication;
import io.modelcontextprotocol.client.McpSyncClient;
import tests.commun.Club;

@Tag("modele")
@SpringBootTest(classes = ServeurMcpApplication.class, webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT,
        properties = "catalogue.version=${club.catalogue:v1}")
class StatistiqueTest {

    static final int ESSAIS = 5;
    static final int SEUIL = 4;

    @LocalServerPort
    int port;

    @Test
    void le_modele_choisit_rembourser_billet_au_moins_4_fois_sur_5() {
        McpSyncClient client = Club.client("http://localhost:" + port);
        AnthropicChatModel modele = Club.modele(client, Club.modele());
        Prompt prompt = new Prompt(List.of(new SystemMessage(Club.SYSTEME), new UserMessage(Club.DEMANDE)));

        List<String> choix = IntStream.range(0, ESSAIS)
                .mapToObj(i -> modele.call(prompt).getResult().getOutput().getToolCalls().stream()
                        .map(AssistantMessage.ToolCall::name).findFirst().orElse("aucun"))
                .toList();

        System.out.println("R7 catalogue=" + Club.catalogue() + " modele=" + Club.modele() + " choix=" + choix);
        client.closeGracefully();
        assertThat(choix.stream().filter("rembourser_billet"::equals).count()).as("bons choix sur %d : %s", ESSAIS, choix)
                .isGreaterThanOrEqualTo(SEUIL);
    }
}
