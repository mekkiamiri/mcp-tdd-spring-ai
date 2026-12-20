package club.e2e;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.model.ChatModel;
import org.springframework.ai.mcp.modern.client.McpModernConnectionInfo;
import org.springframework.ai.mcp.modern.client.McpModernToolNamePrefixGenerator;
import org.springframework.ai.mcp.modern.client.SyncModernMcpConnection;
import org.springframework.ai.mcp.modern.client.SyncModernMcpToolCallbackProvider;
import org.springframework.ai.tool.ToolCallback;
import org.springframework.ai.tool.definition.ToolDefinition;
import org.springframework.ai.tool.execution.ToolExecutionException;

import io.modelcontextprotocol.modern.McpSchema;
import io.modelcontextprotocol.modern.client.McpSyncClient;
import tools.jackson.databind.json.JsonMapper;

public final class TestAgent {

    private static final JsonMapper JSON = JsonMapper.builder().build();

    private final ChatClient chat;
    private final List<ToolCallback> tools;
    private final String system;

    public TestAgent(ChatModel model, McpSyncClient client, String system) {
        this.chat = ChatClient.create(model);
        this.tools = Arrays.asList(SyncModernMcpToolCallbackProvider.builder()
                .connection(SyncModernMcpConnection.shared(new McpModernConnectionInfo("club",
                        McpSchema.Implementation.builder("e2e-test-agent", "0.1.0").build()), client))
                .toolNamePrefixGenerator(McpModernToolNamePrefixGenerator.noPrefix()).build().getToolCallbacks());
        this.system = system;
    }

    public Trial ask(String words) {
        List<Call> calls = new ArrayList<>();
        List<ToolCallback> recorded = tools.stream().<ToolCallback>map(tool -> new Recorded(tool, calls)).toList();
        String answer = chat.prompt().system(system).user(words).toolCallbacks(recorded).call().content();
        return new Trial(calls, answer, Map.of());
    }

    private record Recorded(ToolCallback delegate, List<Call> calls) implements ToolCallback {

        @Override
        public ToolDefinition getToolDefinition() {
            return delegate.getToolDefinition();
        }

        @Override
        public String call(String toolInput) {
            Map<String, Object> arguments = new LinkedHashMap<>();
            JSON.readTree(toolInput).properties()
                    .forEach(field -> arguments.put(field.getKey(), JSON.treeToValue(field.getValue(), Object.class)));
            try {
                String reply = delegate.call(toolInput);
                calls.add(new Call(getToolDefinition().name(), arguments, false, reply));
                return reply;
            } catch (ToolExecutionException e) {
                calls.add(new Call(getToolDefinition().name(), arguments, true, String.valueOf(e.getCause())));
                throw e;
            }
        }
    }
}
