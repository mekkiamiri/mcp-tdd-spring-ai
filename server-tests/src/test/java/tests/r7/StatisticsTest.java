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
import org.springframework.test.context.ActiveProfiles;
import org.springframework.boot.test.web.server.LocalServerPort;

import example.variants.CatalogVariants;
import io.modelcontextprotocol.modern.client.McpSyncClient;
import tests.common.Club;

@Tag("model")
@SpringBootTest(classes = CatalogVariants.class, webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@ActiveProfiles(resolver = CatalogVariants.Selected.class)
class StatisticsTest {

    static final int ATTEMPTS = 5;
    static final int THRESHOLD = 4;

    @LocalServerPort
    int port;

    @Test
    void the_model_chooses_refund_ticket_at_least_4_times_out_of_5() {
        McpSyncClient client = Club.client("http://localhost:" + port);
        AnthropicChatModel model = Club.model(client, Club.model());
        Prompt prompt = new Prompt(List.of(new SystemMessage(Club.SYSTEM), new UserMessage(Club.REQUEST)));

        List<String> choices = IntStream.range(0, ATTEMPTS)
                .mapToObj(i -> model.call(prompt).getResult().getOutput().getToolCalls().stream()
                        .map(AssistantMessage.ToolCall::name).findFirst().orElse("none"))
                .toList();

        System.out.println("R7 catalog=" + Club.catalog() + " model=" + Club.model() + " choices=" + choices);
        assertThat(choices.stream().filter("refund_ticket"::equals).count()).as("good choices out of %d: %s", ATTEMPTS, choices)
                .isGreaterThanOrEqualTo(THRESHOLD);
    }
}
