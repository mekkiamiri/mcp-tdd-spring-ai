package club.agent;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

import org.bsc.langgraph4j.action.NodeAction;
import org.springframework.ai.tool.ToolCallback;

public class ToolsNode implements NodeAction<ExchangeState> {

    private final Map<String, ToolCallback> tools;

    public ToolsNode(List<ToolCallback> tools) {
        this.tools = tools.stream().collect(Collectors.toMap(o -> o.getToolDefinition().name(), Function.identity()));
    }

    @Override
    public Map<String, Object> apply(ExchangeState state) {
        List<ExecutedCall> done = new ArrayList<>();
        for (RequestedCall requested : state.toExecute()) {
            ToolCallback tool = tools.get(requested.tool());
            String result = tool == null ? "Unknown tool: " + requested.tool() + "."
                    : tool.call(requested.arguments());
            done.add(new ExecutedCall(requested.id(), requested.tool(), requested.arguments(), result));
        }
        return Map.of(ExchangeState.CALLS, done, ExchangeState.TO_EXECUTE, List.of());
    }
}
