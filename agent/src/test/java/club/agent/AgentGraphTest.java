package club.agent;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;

import org.bsc.langgraph4j.CompiledGraph;
import org.bsc.langgraph4j.RunnableConfig;
import org.bsc.langgraph4j.checkpoint.MemorySaver;
import org.bsc.langgraph4j.state.StateSnapshot;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.springframework.ai.agent.test.ScriptedChatModel;
import org.springframework.ai.chat.messages.ToolResponseMessage;
import org.springframework.ai.model.tool.ToolCallingChatOptions;

class AgentGraphTest {

    static final String REQUEST = "I have ticket B-2026-0042 for Saturday, I'd like to exchange it for Sunday's match.";

    static ClubServer server;

    @BeforeAll
    static void start() {
        server = ClubServer.start("v1", "B-2026-0042");
    }

    @AfterAll
    static void stop() {
        server.close();
    }

    @Test
    void the_agent_searches_the_match_then_exchanges_the_ticket_with_a_scripted_model() throws Exception {
        ScriptedChatModel model = new ScriptedChatModel()
                .replyWithToolCall("search_match", "{\"competition\":\"league\"}")
                .replyWithToolCall("exchange_ticket", "{\"ticket_number\":\"B-2026-0042\",\"target_match\":\"M-09\"}")
                .reply("Your ticket is exchanged for Sunday's match.");

        try (ClubMcp club = ClubMcp.connect(server.url())) {
            MemorySaver memory = new MemorySaver();
            CompiledGraph<ExchangeState> graph = ExchangeAgent.compile(model, club.tools(), memory);
            RunnableConfig config = RunnableConfig.builder().threadId("fan-42").build();

            ExchangeState end = graph.invoke(Map.of(ExchangeState.REQUEST, REQUEST), config).orElseThrow();

            assertThat(end.trajectory()).containsExactly("search_match", "exchange_ticket");
            assertThat(end.calls().get(1).result()).contains("B-2026-0042 exchanged for a seat at M-09");
            assertThat(end.answer()).isEqualTo("Your ticket is exchanged for Sunday's match.");

            assertThat(model.getPrompts()).hasSize(3);
            ToolCallingChatOptions options = (ToolCallingChatOptions) model.getPrompts().getFirst().getOptions();
            assertThat(options.getToolCallbacks()).extracting(tool -> tool.getToolDefinition().name())
                    .contains("search_match", "exchange_ticket");
            assertThat(model.getPrompts().get(1).getInstructions())
                    .filteredOn(ToolResponseMessage.class::isInstance)
                    .extracting(message -> ((ToolResponseMessage) message).getResponses().getFirst().responseData())
                    .singleElement().asString().contains("M-09 Sunday 4 pm");

            List<String> nodes = new ArrayList<>(graph.getStateHistory(config).stream().map(StateSnapshot::node).toList());
            Collections.reverse(nodes);
            assertThat(nodes).containsSubsequence("model", "tools", "model", "tools", "model");
            assertThat(server.toolCalls()).isEqualTo(2);
        }
    }
}
