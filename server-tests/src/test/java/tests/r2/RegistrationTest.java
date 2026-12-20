package tests.r2;

import static org.assertj.core.api.Assertions.assertThat;

import java.net.URI;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

import org.assertj.core.api.InstanceOfAssertFactories;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;

import example.club.McpServerApplication;
import io.modelcontextprotocol.modern.McpSchema;
import io.modelcontextprotocol.modern.client.McpClient;
import io.modelcontextprotocol.modern.client.McpSyncClient;
import io.modelcontextprotocol.modern.client.transport.HttpClientMcpTransport;

@SpringBootTest(classes = McpServerApplication.class, webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT,
        properties = "catalog.version=v1")
class RegistrationTest {

    @LocalServerPort
    int port;

    McpSyncClient client;

    @BeforeEach
    void connect() {
        client = McpClient.sync(HttpClientMcpTransport.builder(URI.create("http://localhost:" + port + "/mcp")).build())
                .build();
    }

    @Test
    void every_tool_is_registered_with_its_required_parameters() {
        Map<String, McpSchema.Tool> tools = client.listTools().list().tools().stream()
                .collect(Collectors.toMap(McpSchema.Tool::name, Function.identity()));

        assertThat(tools).hasEntrySatisfying("refund_ticket", tool -> requires(tool, "ticket_number"))
                .hasEntrySatisfying("exchange_ticket", tool -> requires(tool, "ticket_number", "target_match"))
                .hasEntrySatisfying("search_match", tool -> requires(tool, "competition"));
    }

    static void requires(McpSchema.Tool tool, String... parameters) {
        assertThat(tool.description()).isNotBlank();
        assertThat(tool.inputSchema()).extractingByKey("properties").asInstanceOf(InstanceOfAssertFactories.MAP)
                .containsOnlyKeys((Object[]) parameters);
        assertThat(tool.inputSchema()).containsEntry("required", List.of(parameters));
    }

    @Test
    void catalog_v1_exposes_exactly_three_tools() {
        assertThat(client.listTools().list().tools()).extracting(McpSchema.Tool::name)
                .containsExactlyInAnyOrder("search_match", "refund_ticket", "exchange_ticket");
    }

    @Test
    void the_server_speaks_spec_2026_07_28_and_announces_its_tools_through_server_discover() {
        McpSchema.DiscoverResult discovery = client.discover();

        assertThat(discovery.supportedVersions()).contains("2026-07-28");
        assertThat(discovery.capabilities().tools()).isNotNull();
    }
}
