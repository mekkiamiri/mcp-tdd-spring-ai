package io.github.mekkiamiri.toolchoice.model;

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

import io.github.mekkiamiri.toolchoice.domain.Choice;
import io.modelcontextprotocol.modern.McpSchema;
import io.modelcontextprotocol.modern.client.McpClient;
import io.modelcontextprotocol.modern.client.McpSyncClient;
import io.modelcontextprotocol.modern.client.transport.HttpClientMcpTransport;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

final class SpringAiModel implements Model {

    private static final JsonMapper JSON = JsonMapper.builder().build();
    private static final McpModernConnectionInfo CONNECTION = new McpModernConnectionInfo("witness",
            McpSchema.Implementation.builder("tool-choice", "0.1.0").build());

    private final ChatModel chatModel;
    private final ModelContext context;
    private final Pricing pricing;
    private final Budget budget;

    SpringAiModel(ChatModel chatModel, ModelContext context, Pricing pricing, Budget budget) {
        this.chatModel = chatModel;
        this.context = context;
        this.pricing = pricing;
        this.budget = budget;
    }

    @Override
    public Choice choose(String request) {
        budget.reserve();
        McpSyncClient client = McpClient.sync(HttpClientMcpTransport.builder(context.witnessServer()).build()).build();
        List<String> mcpNames = client.listTools().list().tools().stream().map(McpSchema.Tool::name).toList();
        List<ToolCallback> tools = List.of(SyncModernMcpToolCallbackProvider.builder()
                .connection(SyncModernMcpConnection.shared(CONNECTION, client))
                .toolNamePrefixGenerator(McpModernToolNamePrefixGenerator.noPrefix()).build().getToolCallbacks());
        ChatClient.ChatClientRequestSpec prompt = ChatClient.create(chatModel).prompt()
                .advisors(ToolCallingAdvisor.builder().toolExecutionEligibilityChecker(response -> false).build())
                .toolCallbacks(tools).user(request);
        if (!context.system().isBlank()) {
            prompt = prompt.system(context.system());
        }
        ChatResponse response = prompt.call().chatResponse();
        Usage usage = response.getMetadata().getUsage();
        budget.add(pricing.cost(tokens(usage.getPromptTokens()), tokens(usage.getCompletionTokens())));
        AssistantMessage message = response.getResult().getOutput();
        if (message.getToolCalls().isEmpty()) {
            return Choice.none(message.getText());
        }
        AssistantMessage.ToolCall call = message.getToolCalls().getFirst();
        Map<String, Object> arguments = new LinkedHashMap<>();
        for (Map.Entry<String, JsonNode> field : JSON.readTree(call.arguments()).properties()) {
            arguments.put(field.getKey(), JSON.treeToValue(field.getValue(), Object.class));
        }
        return Choice.tool(mcpName(call.name(), mcpNames), arguments);
    }

    @Override
    public String name() {
        return context.modelName();
    }

    @Override
    public double spent() {
        return budget.spent();
    }

    static long tokens(Integer count) {
        return count == null ? 0 : count;
    }

    static String mcpName(String calledName, List<String> mcpNames) {
        return mcpNames.stream().filter(calledName::endsWith).max(Comparator.comparingInt(String::length)).orElse(calledName);
    }
}
