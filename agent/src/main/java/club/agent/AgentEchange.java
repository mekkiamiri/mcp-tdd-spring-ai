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

public final class AgentEchange {

    public static final String MODELE = "modele";

    private AgentEchange() {
    }

    public static CompiledGraph<EtatAgent> compiler(ChatModel modele, List<ToolCallback> outils,
            BaseCheckpointSaver memoire) throws GraphStateException {
        return new StateGraph<>(EtatAgent.SCHEMA, EtatAgent::new)
                .addNode(MODELE, node_async(new NoeudModele(modele, outils)))
                .addNode(Routage.OUTILS, node_async(new NoeudOutils(outils)))
                .addEdge(START, MODELE)
                .addConditionalEdges(MODELE, edge_async(Routage::apresModele),
                        Map.of(Routage.OUTILS, Routage.OUTILS, Routage.FIN, END))
                .addEdge(Routage.OUTILS, MODELE)
                .compile(CompileConfig.builder().checkpointSaver(memoire).releaseThread(false).build());
    }
}
