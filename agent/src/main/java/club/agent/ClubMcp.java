package club.agent;

import java.net.URI;
import java.util.List;

import org.springframework.ai.mcp.McpToolNamePrefixGenerator;
import org.springframework.ai.mcp.SyncMcpToolCallbackProvider;
import org.springframework.ai.tool.ToolCallback;

import io.modelcontextprotocol.client.McpClient;
import io.modelcontextprotocol.client.McpSyncClient;
import io.modelcontextprotocol.client.transport.HttpClientStreamableHttpTransport;

public final class ClubMcp implements AutoCloseable {

    private final McpSyncClient client;

    private ClubMcp(McpSyncClient client) {
        this.client = client;
    }

    public static ClubMcp connecter(String url) {
        URI adresse = URI.create(url);
        McpSyncClient client = McpClient.sync(HttpClientStreamableHttpTransport.builder(adresse.resolve("/").toString())
                .endpoint(adresse.getPath()).build()).build();
        client.initialize();
        return new ClubMcp(client);
    }

    public List<ToolCallback> outils() {
        return List.of(SyncMcpToolCallbackProvider.builder().mcpClients(client)
                .toolNamePrefixGenerator(McpToolNamePrefixGenerator.noPrefix()).build().getToolCallbacks());
    }

    @Override
    public void close() {
        client.closeGracefully();
    }
}
