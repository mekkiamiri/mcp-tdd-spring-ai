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
import org.springframework.test.context.ActiveProfiles;
import org.springframework.boot.test.web.server.LocalServerPort;

import example.variants.CatalogVariants;
import io.modelcontextprotocol.modern.client.McpSyncClient;
import tests.common.Club;

@Tag("model")
@SpringBootTest(classes = CatalogVariants.class, webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@ActiveProfiles(resolver = CatalogVariants.Selected.class)
class ProductionModelTest {

    @LocalServerPort
    int port;

    static List<String> models() {
        return Club.models();
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("models")
    void each_production_model_refunds_the_sick_fan_4_times_out_of_5(String modelName) {
        McpSyncClient client = Club.client("http://localhost:" + port);
        AnthropicChatModel model = Club.model(client, modelName);
        Prompt prompt = new Prompt(List.of(new SystemMessage(Club.SYSTEM), new UserMessage(Club.REQUEST)));

        List<String> choices = IntStream.range(0, 5).mapToObj(i -> model.call(prompt).getResult().getOutput()
                .getToolCalls().stream().map(AssistantMessage.ToolCall::name).findFirst().orElse("none")).toList();

        System.out.println("R9 catalog=" + Club.catalog() + " model=" + modelName + " choices=" + choices);
        assertThat(choices.stream().filter("refund_ticket"::equals).count()).as("%s: %s", modelName, choices)
                .isGreaterThanOrEqualTo(4);
    }
}
