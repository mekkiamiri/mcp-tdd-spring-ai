package club.agent;

import static org.bsc.langgraph4j.StateGraph.END;
import static org.bsc.langgraph4j.StateGraph.START;
import static org.bsc.langgraph4j.action.AsyncEdgeAction.edge_async;
import static org.bsc.langgraph4j.action.AsyncNodeAction.node_async;

import java.util.List;
import java.util.Map;

import org.bsc.langgraph4j.CompileConfig;
import org.bsc.langgraph4j.CompiledGraph;
import org.bsc.langgraph4j.GraphStateException;
import org.bsc.langgraph4j.StateGraph;
import org.bsc.langgraph4j.checkpoint.BaseCheckpointSaver;
import org.springframework.ai.chat.model.ChatModel;
import org.springframework.ai.tool.ToolCallback;

public final class ExchangeAgent {

    public static final String MODEL = "model";

    private ExchangeAgent() {
    }

    public static CompiledGraph<ExchangeState> compile(ChatModel model, List<ToolCallback> tools,
            BaseCheckpointSaver memory) throws GraphStateException {
        return new StateGraph<>(ExchangeState.SCHEMA, ExchangeState::new)
                .addNode(MODEL, node_async(new ModelNode(model, tools)))
                .addNode(Routing.TOOLS, node_async(new ToolsNode(tools)))
                .addEdge(START, MODEL)
                .addConditionalEdges(MODEL, edge_async(Routing::afterModel),
                        Map.of(Routing.TOOLS, Routing.TOOLS, Routing.DONE, END))
                .addEdge(Routing.TOOLS, MODEL)
                .compile(CompileConfig.builder().checkpointSaver(memory).releaseThread(false).build());
    }
}
