package tests.r8;

import static com.github.tomakehurst.wiremock.client.WireMock.equalToJson;
import static com.github.tomakehurst.wiremock.client.WireMock.post;
import static com.github.tomakehurst.wiremock.client.WireMock.recordSpec;
import static com.github.tomakehurst.wiremock.client.WireMock.urlEqualTo;
import static com.github.tomakehurst.wiremock.core.WireMockConfiguration.options;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.stream.Stream;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.ai.anthropic.AnthropicChatModel;
import org.springframework.ai.anthropic.AnthropicChatOptions;
import org.springframework.ai.chat.messages.AssistantMessage;
import org.springframework.ai.chat.messages.SystemMessage;
import org.springframework.ai.chat.messages.UserMessage;
import org.springframework.ai.chat.prompt.Prompt;
import org.springframework.context.ConfigurableApplicationContext;

import com.github.tomakehurst.wiremock.WireMockServer;
import com.github.tomakehurst.wiremock.client.ResponseDefinitionBuilder;
import com.github.tomakehurst.wiremock.matching.EqualToJsonPattern;
import com.github.tomakehurst.wiremock.stubbing.StubMapping;

import io.modelcontextprotocol.modern.client.McpSyncClient;
import tests.common.Club;
import tools.jackson.databind.json.JsonMapper;
import tools.jackson.databind.node.ObjectNode;

class WireMockReplayTest {

    static final Path CASSETTE = Path.of("src/test/resources/wiremock");
    static final Path RECORDING = Path.of("target/wiremock-recording");
    static final JsonMapper JSON = JsonMapper.builder().build();

    @Test
    void in_v1_the_recorded_choice_is_replayed_without_calling_the_model() {
        assertThat(replay("v1", false)).extracting(AssistantMessage.ToolCall::name).containsExactly("refund_ticket");
    }

    @Test
    void in_v3_the_strict_replay_fails_but_without_saying_that_the_catalog_changed() {
        assertThatThrownBy(() -> replay("v3", false)).hasMessageContaining("404");
    }

    @Test
    void in_v1_1_bis_the_strict_replay_fails_too() {
        assertThatThrownBy(() -> replay("v1.1-bis", false)).hasMessageContaining("404");
    }

    @Test
    void trap_with_the_default_wiremock_setting_the_bait_tool_passes_silently() {
        assertThat(replay("v1.1-bis", true)).extracting(AssistantMessage.ToolCall::name)
                .containsExactly("refund_ticket");
    }

    @Test
    @Tag("model")
    void record_the_cassette_on_v1_with_the_real_model() throws IOException {
        Files.createDirectories(RECORDING.resolve("mappings"));
        WireMockServer cassette = new WireMockServer(options().dynamicPort().usingFilesUnderDirectory(RECORDING.toString()));
        cassette.start();
        cassette.startRecording(recordSpec().forTarget(System.getenv("ANTHROPIC_BASE_URL")).extractTextBodiesOver(1_000_000)
                .matchRequestBodyWithEqualToJson(false, false));
        try (ConfigurableApplicationContext server = Club.start("v1")) {
            List<AssistantMessage.ToolCall> calls = choose(server, cassette.baseUrl(), null);
            assertThat(calls).extracting(AssistantMessage.ToolCall::name).containsExactly("refund_ticket");
        } finally {
            cassette.stopRecording();
            cassette.stop();
        }
        clean(RECORDING);
    }

    static List<AssistantMessage.ToolCall> replay(String version, boolean defaultSetting) {
        WireMockServer cassette = new WireMockServer(options().dynamicPort().usingFilesUnderDirectory(copy().toString()));
        cassette.start();
        if (defaultSetting) {
            List<StubMapping> recorded = List.copyOf(cassette.getStubMappings());
            cassette.resetMappings();
            for (StubMapping stub : recorded) {
                EqualToJsonPattern body = (EqualToJsonPattern) stub.getRequest().getBodyPatterns().getFirst();
                cassette.stubFor(post(urlEqualTo(stub.getRequest().getUrl()))
                        .withRequestBody(equalToJson(body.getExpected(), true, true))
                        .willReturn(ResponseDefinitionBuilder.like(stub.getResponse())));
            }
        }
        try (ConfigurableApplicationContext server = Club.start(version)) {
            return choose(server, cassette.baseUrl(), "replay");
        } finally {
            cassette.stop();
        }
    }

    static Path copy() {
        try {
            Path directory = Files.createDirectories(Path.of("target")).resolve("wiremock-" + System.nanoTime());
            Files.createDirectories(directory.resolve("mappings"));
            try (Stream<Path> files = Files.list(CASSETTE.resolve("mappings"))) {
                for (Path file : files.toList()) {
                    Files.copy(file, directory.resolve("mappings").resolve(file.getFileName()));
                }
            }
            return directory;
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    static List<AssistantMessage.ToolCall> choose(ConfigurableApplicationContext server, String baseUrl, String key) {
        McpSyncClient client = Club.client(Club.url(server));
        AnthropicChatModel model = AnthropicChatModel.builder().options(AnthropicChatOptions.builder()
                .model("claude-haiku-5-5").maxTokens(1024).baseUrl(baseUrl).apiKey(key)
                .toolCallbacks(Club.tools(client).getToolCallbacks()).build()).build();
        return model.call(new Prompt(List.of(new SystemMessage(Club.SYSTEM), new UserMessage(Club.REQUEST))))
                .getResult().getOutput().getToolCalls();
    }

    static void clean(Path directory) throws IOException {
        try (Stream<Path> files = Files.list(directory.resolve("mappings"))) {
            for (Path file : files.toList()) {
                ObjectNode stub = (ObjectNode) JSON.readTree(file.toFile());
                ObjectNode response = (ObjectNode) stub.path("response");
                String type = response.path("headers").path("Content-Type").asString("application/json");
                response.putObject("headers").put("Content-Type", type);
                Files.writeString(file, JSON.writerWithDefaultPrettyPrinter().writeValueAsString(stub) + "\n");
            }
        }
    }
}
