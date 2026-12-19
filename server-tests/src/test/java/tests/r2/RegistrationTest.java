package tests.r2;

import static org.assertj.core.api.Assertions.assertThat;

import java.net.URI;
import java.util.List;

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
    void refund_ticket_is_registered_with_a_required_ticket_number() {
        McpSchema.Tool tool = client.listTools().list().tools().stream()
                .filter(t -> t.name().equals("refund_ticket")).findFirst().orElseThrow();

        assertThat(tool.description()).contains("can no longer come to the match");
        assertThat(tool.inputSchema()).extractingByKey("properties").asInstanceOf(InstanceOfAssertFactories.MAP)
                .containsKey("ticket_number");
        assertThat(tool.inputSchema()).containsEntry("required", List.of("ticket_number"));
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
