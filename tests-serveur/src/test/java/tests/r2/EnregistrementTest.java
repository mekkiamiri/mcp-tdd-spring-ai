package tests.r2;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;

import org.assertj.core.api.InstanceOfAssertFactories;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;

import exemple.club.ServeurMcpApplication;
import io.modelcontextprotocol.client.McpClient;
import io.modelcontextprotocol.client.McpSyncClient;
import io.modelcontextprotocol.client.transport.HttpClientStreamableHttpTransport;
import io.modelcontextprotocol.spec.McpSchema;

@SpringBootTest(classes = ServeurMcpApplication.class, webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT,
        properties = "catalogue.version=v1")
class EnregistrementTest {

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
    void rembourser_billet_est_enregistre_avec_numero_billet_obligatoire() {
        McpSchema.Tool outil = client.listTools().tools().stream()
                .filter(t -> t.name().equals("rembourser_billet")).findFirst().orElseThrow();

        assertThat(outil.description()).contains("ne peut plus venir au match");
        assertThat(outil.inputSchema()).extractingByKey("properties").asInstanceOf(InstanceOfAssertFactories.MAP)
                .containsKey("numero_billet");
        assertThat(outil.inputSchema()).containsEntry("required", List.of("numero_billet"));
    }

    @Test
    void le_catalogue_v1_expose_exactement_trois_outils() {
        assertThat(client.listTools().tools()).extracting(McpSchema.Tool::name)
                .containsExactlyInAnyOrder("chercher_match", "rembourser_billet", "echanger_billet");
    }
}
