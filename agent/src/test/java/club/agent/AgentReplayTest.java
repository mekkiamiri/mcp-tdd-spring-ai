package club.agent;

import static com.github.tomakehurst.wiremock.client.WireMock.recordSpec;
import static com.github.tomakehurst.wiremock.core.WireMockConfiguration.options;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.junit.jupiter.api.Assumptions.assumeFalse;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;
import java.util.stream.Stream;

import org.bsc.langgraph4j.RunnableConfig;
import org.bsc.langgraph4j.checkpoint.MemorySaver;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.ai.chat.model.ChatModel;

import com.github.tomakehurst.wiremock.WireMockServer;

class AgentReplayTest {

    static final boolean RECORD = Boolean.getBoolean("record");
    static final String TICKET = "B-2026-0071";
    static final String REQUEST = "Hello, I have ticket " + TICKET + " for Saturday's league match, "
            + "but I can't come. I'd like to exchange it for Sunday's match.";

    static final Path CASSETTE = Path.of("src/test/resources/cassette-agent");

    WireMockServer cassette;

    static Path copy() {
        try {
            Path directory = Path.of("target", "cassette-agent-" + System.nanoTime());
            Files.createDirectories(directory.resolve("mappings"));
            try (Stream<Path> files = Files.list(CASSETTE.resolve("mappings"))) {
                for (Path file : files.filter(f -> f.toString().endsWith(".json")).toList()) {
                    Files.copy(file, directory.resolve("mappings").resolve(file.getFileName()));
                }
            }
            return directory;
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    @BeforeEach
    void openTheCassette() {
        cassette = new WireMockServer(options().dynamicPort().usingFilesUnderDirectory(
                RECORD ? CASSETTE.toString() : copy().toString()));
        cassette.start();
    }

    @AfterEach
    void closeTheCassette() {
        cassette.stop();
    }

    ExchangeState run(String catalog, ChatModel model) throws Exception {
        try (ClubServer server = ClubServer.start(catalog, TICKET); ClubMcp club = ClubMcp.connect(server.url())) {
            return ExchangeAgent.compile(model, club.tools(), new MemorySaver())
                    .invoke(Map.of(ExchangeState.REQUEST, REQUEST), RunnableConfig.builder().threadId("replay").build())
                    .orElseThrow();
        }
    }

    @Test
    void the_agent_replays_its_trajectory_without_calling_the_model() throws Exception {
        if (RECORD) {
            cassette.startRecording(recordSpec().forTarget(System.getenv("ANTHROPIC_BASE_URL"))
                    .extractTextBodiesOver(10_000_000).matchRequestBodyWithEqualToJson(false, false));
        }
        ChatModel model = HaikuModel.create(cassette.baseUrl(), RECORD ? null : "replay-without-key");

        ExchangeState end = run("v1", model);

        if (RECORD) {
            cassette.stopRecording();
            CassetteCleaner.clean(CASSETTE.resolve("mappings"));
        }
        assertThat(end.trajectory()).containsExactly("search_match", "exchange_ticket");
        assertThat(end.calls().getLast().result()).contains(TICKET + " exchanged for a seat at M-09");
        assertThat(cassette.findAllUnmatchedRequests()).isEmpty();
        assertThat(cassette.getAllServeEvents()).hasSize(3);
    }

    @Test
    void the_cassette_is_stale_when_a_catalog_description_changes() {
        assumeFalse(RECORD);
        ChatModel model = HaikuModel.create(cassette.baseUrl(), "replay-without-key");

        assertThatThrownBy(() -> run("v1-neutral", model)).isInstanceOf(Exception.class);
        assertThat(cassette.findAllUnmatchedRequests()).isNotEmpty();
    }
}
