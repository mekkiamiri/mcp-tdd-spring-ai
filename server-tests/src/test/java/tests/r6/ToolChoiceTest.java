package tests.r6;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.ai.anthropic.AnthropicChatModel;
import org.springframework.ai.chat.messages.AssistantMessage;
import org.springframework.ai.chat.messages.SystemMessage;
import org.springframework.ai.chat.messages.UserMessage;
import org.springframework.ai.chat.model.ChatResponse;
import org.springframework.ai.chat.prompt.Prompt;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.boot.test.web.server.LocalServerPort;

import example.club.CallCounter;
import example.variants.CatalogVariants;
import io.modelcontextprotocol.modern.client.McpSyncClient;
import tests.common.Club;

@Tag("model")
@SpringBootTest(classes = CatalogVariants.class, webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@ActiveProfiles(resolver = CatalogVariants.Selected.class)
class ToolChoiceTest {

    @LocalServerPort
    int port;

    @Autowired
    CallCounter counter;

    McpSyncClient client;

    @BeforeEach
    void connect() {
        client = Club.client("http://localhost:" + port);
        counter.reset();
    }

    @Test
    void the_model_chooses_refund_ticket_without_executing_it() {
        AnthropicChatModel model = Club.model(client, Club.model());

        ChatResponse response = model.call(new Prompt(List.of(new SystemMessage(Club.SYSTEM), new UserMessage(Club.REQUEST))));

        List<AssistantMessage.ToolCall> calls = response.getResult().getOutput().getToolCalls();
        System.out.println("R6 catalog=" + Club.catalog() + " model=" + Club.model() + " calls=" + calls
                + " text=" + response.getResult().getOutput().getText() + " usage=" + response.getMetadata().getUsage());
        assertThat(calls).extracting(AssistantMessage.ToolCall::name).containsExactly("refund_ticket");
        assertThat(calls.getFirst().arguments()).contains("\"ticket_number\"").contains("B-2026-0042");
        assertThat(counter.toolCalls()).isZero();
    }
}
