package club.agent;

import java.net.URI;
import java.util.List;

import org.springframework.ai.mcp.modern.client.McpModernConnectionInfo;
import org.springframework.ai.mcp.modern.client.McpModernToolNamePrefixGenerator;
import org.springframework.ai.mcp.modern.client.SyncModernMcpConnection;
import org.springframework.ai.mcp.modern.client.SyncModernMcpToolCallbackProvider;
import org.springframework.ai.tool.ToolCallback;

import io.modelcontextprotocol.modern.McpSchema;
import io.modelcontextprotocol.modern.client.McpClient;
import io.modelcontextprotocol.modern.client.McpSyncClient;
import io.modelcontextprotocol.modern.client.transport.HttpClientMcpTransport;

public final class ClubMcp implements AutoCloseable {

    private final SyncModernMcpToolCallbackProvider tools;

    private ClubMcp(SyncModernMcpToolCallbackProvider tools) {
        this.tools = tools;
    }

    public static ClubMcp connect(String url) {
        McpSyncClient client = McpClient.sync(HttpClientMcpTransport.builder(URI.create(url)).build()).build();
        McpModernConnectionInfo connection = new McpModernConnectionInfo("club",
                McpSchema.Implementation.builder("club-agent", "0.1.0").build());
        return new ClubMcp(SyncModernMcpToolCallbackProvider.builder()
                .connection(SyncModernMcpConnection.shared(connection, client))
                .toolNamePrefixGenerator(McpModernToolNamePrefixGenerator.noPrefix()).build());
    }

    public List<ToolCallback> tools() {
        return List.of(tools.getToolCallbacks());
    }

    @Override
    public void close() {
    }
}
