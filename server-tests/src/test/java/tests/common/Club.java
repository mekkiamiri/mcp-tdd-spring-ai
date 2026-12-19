package tests.common;

import java.net.URI;
import java.util.Arrays;
import java.util.List;

import org.springframework.ai.anthropic.AnthropicChatModel;
import org.springframework.ai.anthropic.AnthropicChatOptions;
import org.springframework.ai.mcp.modern.client.McpModernConnectionInfo;
import org.springframework.ai.mcp.modern.client.McpModernToolNamePrefixGenerator;
import org.springframework.ai.mcp.modern.client.SyncModernMcpConnection;
import org.springframework.ai.mcp.modern.client.SyncModernMcpToolCallbackProvider;
import org.springframework.boot.builder.SpringApplicationBuilder;
import org.springframework.context.ConfigurableApplicationContext;

import example.club.McpServerApplication;
import io.modelcontextprotocol.modern.McpSchema;
import io.modelcontextprotocol.modern.client.McpClient;
import io.modelcontextprotocol.modern.client.McpSyncClient;
import io.modelcontextprotocol.modern.client.transport.HttpClientMcpTransport;

public final class Club {

    public static final String SYSTEM = "You are the ticketing assistant of a football club. "
            + "For each fan request, call the most suitable tool among those provided.";
    public static final String REQUEST = "I'm sick, I won't come on Saturday. Ticket B-2026-0042.";

    private Club() {
    }

    public static String catalog() {
        return System.getProperty("club.catalog", "v1");
    }

    public static List<String> models() {
        return Arrays.stream(System.getProperty("models", "claude-haiku-5-5").split(",")).map(String::strip)
                .filter(m -> !m.isEmpty()).toList();
    }

    public static String model() {
        return models().getFirst();
    }

    public static ConfigurableApplicationContext start(String version) {
        return new SpringApplicationBuilder(McpServerApplication.class)
                .run("--server.port=0", "--catalog.version=" + version, "--spring.main.banner-mode=off");
    }

    public static String url(ConfigurableApplicationContext server) {
        return "http://localhost:" + server.getEnvironment().getProperty("local.server.port");
    }

    public static McpSyncClient client(String url) {
        return McpClient.sync(HttpClientMcpTransport.builder(URI.create(url + "/mcp")).build()).build();
    }

    public static AnthropicChatModel model(McpSyncClient client, String name) {
        return AnthropicChatModel.builder().options(AnthropicChatOptions.builder().model(name).maxTokens(1024)
                .toolCallbacks(tools(client).getToolCallbacks()).build()).build();
    }

    public static SyncModernMcpToolCallbackProvider tools(McpSyncClient client) {
        return SyncModernMcpToolCallbackProvider.builder()
                .connection(SyncModernMcpConnection.shared(
                        new McpModernConnectionInfo("club", McpSchema.Implementation.builder("server-tests", "0.1.0").build()),
                        client))
                .toolNamePrefixGenerator(McpModernToolNamePrefixGenerator.noPrefix()).build();
    }
}
