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

import exemple.club.ServeurMcpApplication;
import io.modelcontextprotocol.modern.client.McpClient;
import io.modelcontextprotocol.modern.client.McpSyncClient;
import io.modelcontextprotocol.modern.client.transport.HttpClientMcpTransport;
import io.modelcontextprotocol.modern.McpException;
import io.modelcontextprotocol.modern.McpSchema;

@SpringBootTest(classes = ServeurMcpApplication.class, webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT,
        properties = "catalogue.version=v1")
@DirtiesContext(classMode = DirtiesContext.ClassMode.AFTER_EACH_TEST_METHOD)
class AppelTest {

    @LocalServerPort
    int port;

    McpSyncClient client;

    @BeforeEach
    void connecter() {
        client = McpClient.sync(HttpClientMcpTransport.builder(URI.create("http://localhost:" + port + "/mcp")).build())
                .build();
    }

    @Test
    void un_appel_valide_rembourse_le_billet() {
        McpSchema.CallToolResult resultat = client.tool("rembourser_billet").arguments(Map.of("numero_billet", "B-2026-0042")).call();

        assertThat(resultat.isError()).isFalse();
        assertThat(((McpSchema.TextContent) resultat.content().getFirst()).text()).contains("B-2026-0042");
    }

    @Test
    void un_numero_manquant_rend_une_erreur_mcp_propre() {
        McpSchema.CallToolResult resultat = client.tool("rembourser_billet").arguments(Map.of()).call();

        assertThat(resultat.isError()).isTrue();
        assertThat(((McpSchema.TextContent) resultat.content().getFirst()).text()).contains("numero_billet");
    }

    @Test
    void un_outil_inconnu_rend_une_erreur_json_rpc() {
        assertThatThrownBy(() -> client.tool(McpSchema.Tool.builder("annuler_saison", Map.of("type", "object")).build()).arguments(Map.of()).call())
                .isInstanceOf(McpException.class);
    }
}
