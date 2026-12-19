package tests.r3;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.Map;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.test.annotation.DirtiesContext;

import exemple.club.ServeurMcpApplication;
import io.modelcontextprotocol.client.McpClient;
import io.modelcontextprotocol.client.McpSyncClient;
import io.modelcontextprotocol.client.transport.HttpClientStreamableHttpTransport;
import io.modelcontextprotocol.spec.McpError;
import io.modelcontextprotocol.spec.McpSchema;

@SpringBootTest(classes = ServeurMcpApplication.class, webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT,
        properties = "catalogue.version=v1")
@DirtiesContext(classMode = DirtiesContext.ClassMode.AFTER_EACH_TEST_METHOD)
class AppelTest {

    @LocalServerPort
    int port;

    McpSyncClient client;

    @BeforeEach
    void connecter() {
        client = McpClient.sync(HttpClientStreamableHttpTransport.builder("http://localhost:" + port).build()).build();
        client.initialize();
    }

    @AfterEach
    void fermer() {
        client.closeGracefully();
    }

    @Test
    void un_appel_valide_rembourse_le_billet() {
        McpSchema.CallToolResult resultat = client.callTool(
                new McpSchema.CallToolRequest("rembourser_billet", Map.of("numero_billet", "B-2026-0042")));

        assertThat(resultat.isError()).isFalse();
        assertThat(((McpSchema.TextContent) resultat.content().getFirst()).text()).contains("B-2026-0042");
    }

    @Test
    void un_numero_manquant_rend_une_erreur_mcp_propre() {
        McpSchema.CallToolResult resultat = client.callTool(new McpSchema.CallToolRequest("rembourser_billet", Map.of()));

        assertThat(resultat.isError()).isTrue();
        assertThat(((McpSchema.TextContent) resultat.content().getFirst()).text()).contains("numero_billet");
    }

    @Test
    void un_outil_inconnu_rend_une_erreur_json_rpc() {
        assertThatThrownBy(() -> client.callTool(new McpSchema.CallToolRequest("annuler_saison", Map.of())))
                .isInstanceOf(McpError.class);
    }
}
