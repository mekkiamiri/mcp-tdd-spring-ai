package io.github.mekkiamiri.choixoutil.modele;

import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.client.advisor.ToolCallingAdvisor;
import org.springframework.ai.chat.messages.AssistantMessage;
import org.springframework.ai.chat.metadata.Usage;
import org.springframework.ai.chat.model.ChatModel;
import org.springframework.ai.chat.model.ChatResponse;
import org.springframework.ai.mcp.modern.client.McpModernConnectionInfo;
import org.springframework.ai.mcp.modern.client.McpModernToolNamePrefixGenerator;
import org.springframework.ai.mcp.modern.client.SyncModernMcpConnection;
import org.springframework.ai.mcp.modern.client.SyncModernMcpToolCallbackProvider;
import org.springframework.ai.tool.ToolCallback;

import io.github.mekkiamiri.choixoutil.domaine.Choix;
import io.modelcontextprotocol.modern.McpSchema;
import io.modelcontextprotocol.modern.client.McpClient;
import io.modelcontextprotocol.modern.client.McpSyncClient;
import io.modelcontextprotocol.modern.client.transport.HttpClientMcpTransport;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

final class ModeleSpringAi implements Modele {

    private static final JsonMapper JSON = JsonMapper.builder().build();
    private static final McpModernConnectionInfo CONNEXION = new McpModernConnectionInfo("temoin",
            McpSchema.Implementation.builder("choix-outil", "0.1.0").build());

    private final ChatModel chatModel;
    private final ContexteModele contexte;
    private final Tarif tarif;
    private final Budget budget;

    ModeleSpringAi(ChatModel chatModel, ContexteModele contexte, Tarif tarif, Budget budget) {
        this.chatModel = chatModel;
        this.contexte = contexte;
        this.tarif = tarif;
        this.budget = budget;
    }

    @Override
    public Choix choisir(String demande) {
        budget.reserver();
        McpSyncClient client = McpClient.sync(HttpClientMcpTransport.builder(contexte.serveurTemoin()).build()).build();
        List<String> nomsMcp = client.listTools().list().tools().stream().map(McpSchema.Tool::name).toList();
        List<ToolCallback> outils = List.of(SyncModernMcpToolCallbackProvider.builder()
                .connection(SyncModernMcpConnection.shared(CONNEXION, client))
                .toolNamePrefixGenerator(McpModernToolNamePrefixGenerator.noPrefix()).build().getToolCallbacks());
        ChatClient.ChatClientRequestSpec requete = ChatClient.create(chatModel).prompt()
                .advisors(ToolCallingAdvisor.builder().toolExecutionEligibilityChecker(reponse -> false).build())
                .toolCallbacks(outils).user(demande);
        if (!contexte.systeme().isBlank()) {
            requete = requete.system(contexte.systeme());
        }
        ChatResponse reponse = requete.call().chatResponse();
        Usage usage = reponse.getMetadata().getUsage();
        budget.ajouter(tarif.cout(jetons(usage.getPromptTokens()), jetons(usage.getCompletionTokens())));
        AssistantMessage message = reponse.getResult().getOutput();
        if (message.getToolCalls().isEmpty()) {
            return Choix.aucun(message.getText());
        }
        AssistantMessage.ToolCall appel = message.getToolCalls().getFirst();
        Map<String, Object> arguments = new LinkedHashMap<>();
        for (Map.Entry<String, JsonNode> champ : JSON.readTree(appel.arguments()).properties()) {
            arguments.put(champ.getKey(), JSON.treeToValue(champ.getValue(), Object.class));
        }
        return Choix.outil(nomMcp(appel.name(), nomsMcp), arguments);
    }

    @Override
    public String nom() {
        return contexte.nomModele();
    }

    @Override
    public double depense() {
        return budget.depense();
    }

    static long jetons(Integer nombre) {
        return nombre == null ? 0 : nombre;
    }

    static String nomMcp(String nomAppele, List<String> nomsMcp) {
        return nomsMcp.stream().filter(nomAppele::endsWith).max(Comparator.comparingInt(String::length)).orElse(nomAppele);
    }
}
