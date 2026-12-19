package tests.r2;

import static org.assertj.core.api.Assertions.assertThat;

import java.net.URI;
import java.util.List;

import org.assertj.core.api.InstanceOfAssertFactories;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;

import exemple.club.ServeurMcpApplication;
import io.modelcontextprotocol.modern.client.McpClient;
import io.modelcontextprotocol.modern.client.McpSyncClient;
import io.modelcontextprotocol.modern.client.transport.HttpClientMcpTransport;
import io.modelcontextprotocol.modern.McpSchema;

@SpringBootTest(classes = ServeurMcpApplication.class, webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT,
        properties = "catalogue.version=v1")
class EnregistrementTest {

    @LocalServerPort
    int port;

    McpSyncClient client;

    @BeforeEach
    void connecter() {
        client = McpClient.sync(HttpClientMcpTransport.builder(URI.create("http://localhost:" + port + "/mcp")).build())
                .build();
    }

    @Test
    void rembourser_billet_est_enregistre_avec_numero_billet_obligatoire() {
        McpSchema.Tool outil = client.listTools().list().tools().stream()
                .filter(t -> t.name().equals("rembourser_billet")).findFirst().orElseThrow();

        assertThat(outil.description()).contains("ne peut plus venir au match");
        assertThat(outil.inputSchema()).extractingByKey("properties").asInstanceOf(InstanceOfAssertFactories.MAP)
                .containsKey("numero_billet");
        assertThat(outil.inputSchema()).containsEntry("required", List.of("numero_billet"));
    }

    @Test
    void le_catalogue_v1_expose_exactement_trois_outils() {
        assertThat(client.listTools().list().tools()).extracting(McpSchema.Tool::name)
                .containsExactlyInAnyOrder("chercher_match", "rembourser_billet", "echanger_billet");
    }

    @Test
    void le_serveur_parle_la_spec_2026_07_28_et_annonce_ses_outils_par_server_discover() {
        McpSchema.DiscoverResult decouverte = client.discover();

        assertThat(decouverte.supportedVersions()).contains("2026-07-28");
        assertThat(decouverte.capabilities().tools()).isNotNull();
    }
}
