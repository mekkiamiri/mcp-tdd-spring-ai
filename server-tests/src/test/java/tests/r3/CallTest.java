package tests.r3;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.net.URI;
import java.util.Map;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.test.annotation.DirtiesContext;

import example.club.McpServerApplication;
import io.modelcontextprotocol.modern.McpException;
import io.modelcontextprotocol.modern.McpSchema;
import io.modelcontextprotocol.modern.client.McpClient;
import io.modelcontextprotocol.modern.client.McpSyncClient;
import io.modelcontextprotocol.modern.client.transport.HttpClientMcpTransport;

@SpringBootTest(classes = McpServerApplication.class, webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT,
        properties = "catalog.version=v1")
@DirtiesContext(classMode = DirtiesContext.ClassMode.AFTER_EACH_TEST_METHOD)
class CallTest {

    @LocalServerPort
    int port;

    McpSyncClient client;

    @BeforeEach
    void connect() {
        client = McpClient.sync(HttpClientMcpTransport.builder(URI.create("http://localhost:" + port + "/mcp")).build())
                .build();
    }

    @Test
    void a_valid_call_refunds_the_ticket() {
        McpSchema.CallToolResult result = client.tool("refund_ticket").arguments(Map.of("ticket_number", "B-2026-0042")).call();

        assertThat(result.isError()).isFalse();
        assertThat(((McpSchema.TextContent) result.content().getFirst()).text()).contains("B-2026-0042");
    }

    @Test
    void a_missing_number_returns_a_clean_mcp_error() {
        McpSchema.CallToolResult result = client.tool("refund_ticket").arguments(Map.of()).call();

        assertThat(result.isError()).isTrue();
        assertThat(((McpSchema.TextContent) result.content().getFirst()).text()).contains("ticket_number");
    }

    @Test
    void an_unknown_tool_returns_a_json_rpc_error() {
        assertThatThrownBy(() -> client.tool(McpSchema.Tool.builder("cancel_season", Map.of("type", "object")).build()).arguments(Map.of()).call())
                .isInstanceOf(McpException.class);
    }
}
