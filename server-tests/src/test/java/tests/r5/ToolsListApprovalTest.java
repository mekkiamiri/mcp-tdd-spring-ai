package tests.r5;

import static org.assertj.core.api.Assertions.assertThat;

import java.nio.file.Files;
import java.nio.file.Path;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.context.ConfigurableApplicationContext;

import io.modelcontextprotocol.modern.client.McpSyncClient;
import tests.common.Club;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

class ToolsListApprovalTest {

    static final Path APPROVED = Path.of("src/test/resources/approved-catalog.json");
    static final Path RECEIVED = Path.of("target/received-catalog.json");
    static final JsonMapper JSON = JsonMapper.builder().build();

    @Test
    void tools_list_of_the_served_catalog_is_the_approved_catalog() throws Exception {
        JsonNode received = toolsList(Club.catalog());
        Files.createDirectories(RECEIVED.getParent());
        Files.writeString(RECEIVED, JSON.writerWithDefaultPrettyPrinter().writeValueAsString(received) + "\n");

        assertThat(received).as("tools/list differs from the approved catalog: compare %s and %s, then copy if the change "
                + "is intended", RECEIVED, APPROVED).isEqualTo(JSON.readTree(APPROVED.toFile()));
    }

    @ParameterizedTest(name = "{0}")
    @ValueSource(strings = { "v1.1", "v2", "v3", "v1-neutral", "v1.1-bis", "v1.1-discreet", "v4" })
    void every_other_version_differs_from_the_approved_catalog(String version) {
        assertThat(toolsList(version)).isNotEqualTo(JSON.readTree(APPROVED.toFile()));
    }

    static JsonNode toolsList(String version) {
        try (ConfigurableApplicationContext server = Club.start(version)) {
            McpSyncClient client = Club.client(Club.url(server));
            return JSON.valueToTree(client.listTools().list().tools());
        }
    }
}
