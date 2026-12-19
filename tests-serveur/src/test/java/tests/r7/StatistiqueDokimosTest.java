package tests.r7;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.ai.anthropic.AnthropicChatModel;
import org.springframework.ai.chat.messages.SystemMessage;
import org.springframework.ai.chat.messages.UserMessage;
import org.springframework.ai.chat.prompt.Prompt;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;

import dev.dokimos.core.Dataset;
import dev.dokimos.core.Example;
import dev.dokimos.core.Experiment;
import dev.dokimos.core.ExperimentResult;
import dev.dokimos.core.agents.ToolCall;
import dev.dokimos.core.evaluators.agents.ToolCorrectnessEvaluator;
import exemple.club.ServeurMcpApplication;
import io.modelcontextprotocol.client.McpSyncClient;
import tests.commun.Club;

@Tag("modele")
@SpringBootTest(classes = ServeurMcpApplication.class, webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT,
        properties = "catalogue.version=${club.catalogue:v1}")
class StatistiqueDokimosTest {

    @LocalServerPort
    int port;

    @Test
    void dokimos_le_modele_choisit_rembourser_billet_au_moins_4_fois_sur_5() {
        McpSyncClient client = Club.client("http://localhost:" + port);
        AnthropicChatModel modele = Club.modele(client, Club.modele());

        ExperimentResult resultat = Experiment.builder().name("R7")
                .dataset(Dataset.builder().addExample(Example.builder().input("input", Club.DEMANDE)
                        .expectedOutput("toolCalls", List.of(ToolCall.of("rembourser_billet", Map.of()))).build()).build())
                .task(exemple -> Map.of("toolCalls", modele.call(new Prompt(List.of(new SystemMessage(Club.SYSTEME),
                        new UserMessage(exemple.input())))).getResult().getOutput().getToolCalls().stream()
                        .map(appel -> ToolCall.of(appel.name(), Map.of())).toList()))
                .evaluator(ToolCorrectnessEvaluator.builder().threshold(1.0).build())
                .runs(5).build().run();

        System.out.println("R7-dokimos catalogue=" + Club.catalogue() + " " + resultat.runCount() + " passages, taux "
                + resultat.passRate());
        client.closeGracefully();
        assertThat(resultat.passRate()).isGreaterThanOrEqualTo(0.8);
    }
}
