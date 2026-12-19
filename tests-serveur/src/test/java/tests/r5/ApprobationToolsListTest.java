package tests.r5;

import static org.assertj.core.api.Assertions.assertThat;

import java.nio.file.Files;
import java.nio.file.Path;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.context.ConfigurableApplicationContext;

import io.modelcontextprotocol.client.McpSyncClient;
import tests.commun.Club;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

class ApprobationToolsListTest {

    static final Path APPROUVE = Path.of("src/test/resources/catalogue-approuve.json");
    static final Path RECU = Path.of("target/catalogue-recu.json");
    static final JsonMapper JSON = JsonMapper.builder().build();

    @Test
    void tools_list_du_catalogue_servi_est_le_catalogue_approuve() throws Exception {
        JsonNode recu = toolsList(Club.catalogue());
        Files.createDirectories(RECU.getParent());
        Files.writeString(RECU, JSON.writerWithDefaultPrettyPrinter().writeValueAsString(recu) + "\n");

        assertThat(recu).as("tools/list diffère du catalogue approuvé : comparer %s et %s, puis copier si le changement "
                + "est voulu", RECU, APPROUVE).isEqualTo(JSON.readTree(APPROUVE.toFile()));
    }

    @ParameterizedTest(name = "{0}")
    @ValueSource(strings = { "v1.1", "v2", "v3", "v1-neutre", "v1.1-bis", "v1.1-discret", "v4" })
    void toute_autre_version_differe_du_catalogue_approuve(String version) {
        assertThat(toolsList(version)).isNotEqualTo(JSON.readTree(APPROUVE.toFile()));
    }

    static JsonNode toolsList(String version) {
        try (ConfigurableApplicationContext serveur = Club.demarrer(version)) {
            McpSyncClient client = Club.client(Club.url(serveur));
            JsonNode outils = JSON.valueToTree(client.listTools().tools());
            client.closeGracefully();
            return outils;
        }
    }
}
