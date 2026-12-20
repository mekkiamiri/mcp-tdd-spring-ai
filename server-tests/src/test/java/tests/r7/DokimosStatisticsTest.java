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
import org.springframework.test.context.ActiveProfiles;
import org.springframework.boot.test.web.server.LocalServerPort;

import dev.dokimos.core.Dataset;
import dev.dokimos.core.Example;
import dev.dokimos.core.Experiment;
import dev.dokimos.core.ExperimentResult;
import dev.dokimos.core.agents.ToolCall;
import dev.dokimos.core.evaluators.agents.ToolCorrectnessEvaluator;
import example.variants.CatalogVariants;
import io.modelcontextprotocol.modern.client.McpSyncClient;
import tests.common.Club;

@Tag("model")
@SpringBootTest(classes = CatalogVariants.class, webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@ActiveProfiles(resolver = CatalogVariants.Selected.class)
class DokimosStatisticsTest {

    @LocalServerPort
    int port;

    @Test
    void dokimos_the_model_chooses_refund_ticket_at_least_4_times_out_of_5() {
        McpSyncClient client = Club.client("http://localhost:" + port);
        AnthropicChatModel model = Club.model(client, Club.model());

        ExperimentResult result = Experiment.builder().name("R7")
                .dataset(Dataset.builder().addExample(Example.builder().input("input", Club.REQUEST)
                        .expectedOutput("toolCalls", List.of(ToolCall.of("refund_ticket", Map.of()))).build()).build())
                .task(example -> Map.of("toolCalls", model.call(new Prompt(List.of(new SystemMessage(Club.SYSTEM),
                        new UserMessage(example.input())))).getResult().getOutput().getToolCalls().stream()
                        .map(call -> ToolCall.of(call.name(), Map.of())).toList()))
                .evaluator(ToolCorrectnessEvaluator.builder().threshold(1.0).build())
                .runs(5).build().run();

        System.out.println("R7-dokimos catalog=" + Club.catalog() + " " + result.runCount() + " runs, rate "
                + result.passRate());
        assertThat(result.passRate()).isGreaterThanOrEqualTo(0.8);
    }
}
