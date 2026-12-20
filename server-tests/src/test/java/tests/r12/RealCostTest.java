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
import org.springframework.test.context.ActiveProfiles;
import org.springframework.boot.test.web.server.LocalServerPort;

import example.variants.CatalogVariants;
import io.github.mekkiamiri.toolchoice.model.Pricing;
import io.modelcontextprotocol.modern.client.McpSyncClient;
import tests.common.Club;

@Tag("model")
@SpringBootTest(classes = CatalogVariants.class, webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@ActiveProfiles(resolver = CatalogVariants.Selected.class)
class RealCostTest {

    static final double CAP_PER_CALL = 0.001;

    @LocalServerPort
    int port;

    @Test
    void a_real_tool_choice_costs_less_than_a_thousandth_of_a_dollar() {
        McpSyncClient client = Club.client("http://localhost:" + port);

        ChatResponse response = Club.model(client, Club.model())
                .call(new Prompt(List.of(new SystemMessage(Club.SYSTEM), new UserMessage(Club.REQUEST))));

        Usage usage = response.getMetadata().getUsage();
        double cost = Pricing.forModel(Club.model()).cost(usage.getPromptTokens(), usage.getCompletionTokens());
        System.out.printf("R12 model=%s input=%d output=%d cost=%.6f $%n", Club.model(), usage.getPromptTokens(),
                usage.getCompletionTokens(), cost);
        assertThat(cost).isPositive().isLessThan(CAP_PER_CALL);
    }
}
