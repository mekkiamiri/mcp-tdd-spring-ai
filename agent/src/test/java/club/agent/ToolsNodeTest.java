package club.agent;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Test;
import org.springframework.ai.tool.ToolCallback;
import org.springframework.ai.tool.definition.ToolDefinition;

class ToolsNodeTest {

    static final String ARGUMENTS = "{\"competition\":\"league\"}";

    record FakeTool(String name, String reply, List<String> received) implements ToolCallback {

        @Override
        public ToolDefinition getToolDefinition() {
            return ToolDefinition.builder().name(name).description(name).inputSchema("{}").build();
        }

        @Override
        public String call(String arguments) {
            received.add(arguments);
            return reply;
        }
    }

    @Test
    void the_tools_node_executes_the_requested_call_and_adds_it_to_the_trajectory() throws Exception {
        List<String> received = new ArrayList<>();
        ToolsNode node = new ToolsNode(List.of(new FakeTool("search_match", "M-09 Sunday 4 pm", received)));
        ExchangeState state = new ExchangeState(Map.of(ExchangeState.TO_EXECUTE,
                List.of(new RequestedCall("c1", "search_match", ARGUMENTS))));

        Map<String, Object> update = node.apply(state);

        assertThat(received).containsExactly(ARGUMENTS);
        assertThat(update).containsEntry(ExchangeState.CALLS,
                List.of(new ExecutedCall("c1", "search_match", ARGUMENTS, "M-09 Sunday 4 pm")));
        assertThat(update).containsEntry(ExchangeState.TO_EXECUTE, List.of());
    }

    @Test
    void an_unknown_tool_returns_an_error_readable_by_the_model_without_exception() throws Exception {
        ToolsNode node = new ToolsNode(List.of());
        ExchangeState state = new ExchangeState(Map.of(ExchangeState.TO_EXECUTE,
                List.of(new RequestedCall("c1", "cancel_match", "{}"))));

        Map<String, Object> update = node.apply(state);

        assertThat(update).containsEntry(ExchangeState.CALLS,
                List.of(new ExecutedCall("c1", "cancel_match", "{}", "Unknown tool: cancel_match.")));
    }

    @Test
    void the_edge_goes_to_the_tools_while_the_model_requests_a_call() {
        ExchangeState withCall = new ExchangeState(Map.of(ExchangeState.TO_EXECUTE,
                List.of(new RequestedCall("c1", "search_match", ARGUMENTS))));
        ExchangeState withoutCall = new ExchangeState(Map.of(ExchangeState.TO_EXECUTE, List.of()));

        assertThat(Routing.afterModel(withCall)).isEqualTo(Routing.TOOLS);
        assertThat(Routing.afterModel(withoutCall)).isEqualTo(Routing.DONE);
    }
}
