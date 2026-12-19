package tests.r9;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import java.util.stream.IntStream;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;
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
class ModeleDeProductionTest {

    @LocalServerPort
    int port;

    static List<String> modeles() {
        return Club.modeles();
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("modeles")
    void chaque_modele_de_production_rembourse_le_supporter_malade_4_fois_sur_5(String nomModele) {
        McpSyncClient client = Club.client("http://localhost:" + port);
        AnthropicChatModel modele = Club.modele(client, nomModele);
        Prompt prompt = new Prompt(List.of(new SystemMessage(Club.SYSTEME), new UserMessage(Club.DEMANDE)));

        List<String> choix = IntStream.range(0, 5).mapToObj(i -> modele.call(prompt).getResult().getOutput()
                .getToolCalls().stream().map(AssistantMessage.ToolCall::name).findFirst().orElse("aucun")).toList();

        System.out.println("R9 catalogue=" + Club.catalogue() + " modele=" + nomModele + " choix=" + choix);
        client.closeGracefully();
        assertThat(choix.stream().filter("rembourser_billet"::equals).count()).as("%s : %s", nomModele, choix)
                .isGreaterThanOrEqualTo(4);
    }
}
