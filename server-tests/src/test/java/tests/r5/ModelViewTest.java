package tests.r5;

import static org.assertj.core.api.Assertions.assertThat;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.Comparator;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.ai.tool.ToolCallback;
import org.springframework.ai.tool.definition.ToolDefinition;
import org.springframework.context.ConfigurableApplicationContext;

import tests.common.Club;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;
import tools.jackson.databind.node.ArrayNode;
import tools.jackson.databind.node.ObjectNode;

class ModelViewTest {

    static final Path CAPTURED = Path.of("src/test/resources/model-view");
    static final Path RECEIVED = Path.of("target/model-view");
    static final JsonMapper JSON = JsonMapper.builder().build();

    @ParameterizedTest(name = "{0}")
    @ValueSource(strings = { "v1", "v1.1", "v2", "v3", "v1-neutral", "v1.1-bis", "v1.1-discreet", "v4" })
    void the_model_reads_the_same_tools_as_when_the_catalog_was_measured(String version) throws Exception {
        JsonNode received = modelView(version);
        Files.createDirectories(RECEIVED);
        Files.writeString(RECEIVED.resolve(version + ".json"),
                JSON.writerWithDefaultPrettyPrinter().writeValueAsString(received) + "\n");

        assertThat(received).as("tools sent to the model for %s", version)
                .isEqualTo(JSON.readTree(CAPTURED.resolve(version + ".json").toFile()));
    }

    static JsonNode modelView(String version) {
        try (ConfigurableApplicationContext server = Club.start(version)) {
            ArrayNode tools = JSON.createArrayNode();
            Arrays.stream(Club.tools(Club.client(Club.url(server))).getToolCallbacks())
                    .map(ToolCallback::getToolDefinition).sorted(Comparator.comparing(ToolDefinition::name))
                    .forEach(definition -> {
                        ObjectNode schema = (ObjectNode) JSON.readTree(definition.inputSchema());
                        schema.remove("$schema");
                        tools.addObject().put("name", definition.name()).put("description", definition.description())
                                .set("input_schema", schema);
                    });
            return tools;
        }
    }
}
