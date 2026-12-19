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
import org.springframework.ai.mcp.SyncMcpToolCallbackProvider;
import org.springframework.context.ConfigurableApplicationContext;

import com.github.tomakehurst.wiremock.WireMockServer;
import com.github.tomakehurst.wiremock.client.ResponseDefinitionBuilder;
import com.github.tomakehurst.wiremock.matching.EqualToJsonPattern;
import com.github.tomakehurst.wiremock.stubbing.StubMapping;

import io.modelcontextprotocol.client.McpSyncClient;
import tests.commun.Club;
import tools.jackson.databind.json.JsonMapper;
import tools.jackson.databind.node.ObjectNode;

class RejeuWireMockTest {

    static final Path CASSETTE = Path.of("src/test/resources/wiremock");
    static final Path ENREGISTREMENT = Path.of("target/wiremock-enregistrement");
    static final JsonMapper JSON = JsonMapper.builder().build();

    @Test
    void en_v1_le_choix_enregistre_est_rejoue_sans_appeler_le_modele() {
        assertThat(rejouer("v1", false)).extracting(AssistantMessage.ToolCall::name).containsExactly("rembourser_billet");
    }

    @Test
    void en_v3_le_rejeu_strict_echoue_mais_sans_dire_que_le_catalogue_a_change() {
        assertThatThrownBy(() -> rejouer("v3", false)).hasMessageContaining("404");
    }

    @Test
    void en_v1_1_bis_le_rejeu_strict_echoue_aussi() {
        assertThatThrownBy(() -> rejouer("v1.1-bis", false)).hasMessageContaining("404");
    }

    @Test
    void piege_avec_le_reglage_par_defaut_de_wiremock_l_outil_appat_passe_en_silence() {
        assertThat(rejouer("v1.1-bis", true)).extracting(AssistantMessage.ToolCall::name)
                .containsExactly("rembourser_billet");
    }

    @Test
    @Tag("modele")
    void enregistrer_la_cassette_sur_v1_avec_le_vrai_modele() throws IOException {
        Files.createDirectories(ENREGISTREMENT.resolve("mappings"));
        WireMockServer cassette = new WireMockServer(options().dynamicPort().usingFilesUnderDirectory(ENREGISTREMENT.toString()));
        cassette.start();
        cassette.startRecording(recordSpec().forTarget(System.getenv("ANTHROPIC_BASE_URL")).extractTextBodiesOver(1_000_000)
                .matchRequestBodyWithEqualToJson(false, false));
        try (ConfigurableApplicationContext serveur = Club.demarrer("v1")) {
            List<AssistantMessage.ToolCall> appels = choisir(serveur, cassette.baseUrl(), null);
            assertThat(appels).extracting(AssistantMessage.ToolCall::name).containsExactly("rembourser_billet");
        } finally {
            cassette.stopRecording();
            cassette.stop();
        }
        nettoyer(ENREGISTREMENT);
    }

    static List<AssistantMessage.ToolCall> rejouer(String version, boolean reglageParDefaut) {
        WireMockServer cassette = new WireMockServer(options().dynamicPort().usingFilesUnderDirectory(copie().toString()));
        cassette.start();
        if (reglageParDefaut) {
            List<StubMapping> enregistrees = List.copyOf(cassette.getStubMappings());
            cassette.resetMappings();
            for (StubMapping stub : enregistrees) {
                EqualToJsonPattern corps = (EqualToJsonPattern) stub.getRequest().getBodyPatterns().getFirst();
                cassette.stubFor(post(urlEqualTo(stub.getRequest().getUrl()))
                        .withRequestBody(equalToJson(corps.getExpected(), true, true))
                        .willReturn(ResponseDefinitionBuilder.like(stub.getResponse())));
            }
        }
        try (ConfigurableApplicationContext serveur = Club.demarrer(version)) {
            return choisir(serveur, cassette.baseUrl(), "rejeu");
        } finally {
            cassette.stop();
        }
    }

    static Path copie() {
        try {
            Path dossier = Files.createDirectories(Path.of("target")).resolve("wiremock-" + System.nanoTime());
            Files.createDirectories(dossier.resolve("mappings"));
            try (Stream<Path> fichiers = Files.list(CASSETTE.resolve("mappings"))) {
                for (Path fichier : fichiers.toList()) {
                    Files.copy(fichier, dossier.resolve("mappings").resolve(fichier.getFileName()));
                }
            }
            return dossier;
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    static List<AssistantMessage.ToolCall> choisir(ConfigurableApplicationContext serveur, String baseUrl, String cle) {
        McpSyncClient client = Club.client(Club.url(serveur));
        try {
            AnthropicChatModel modele = AnthropicChatModel.builder().options(AnthropicChatOptions.builder()
                    .model("claude-haiku-5-5").maxTokens(1024).baseUrl(baseUrl).apiKey(cle)
                    .toolCallbacks(new SyncMcpToolCallbackProvider(client).getToolCallbacks()).build()).build();
            return modele.call(new Prompt(List.of(new SystemMessage(Club.SYSTEME), new UserMessage(Club.DEMANDE))))
                    .getResult().getOutput().getToolCalls();
        } finally {
            client.closeGracefully();
        }
    }

    static void nettoyer(Path dossier) throws IOException {
        try (Stream<Path> fichiers = Files.list(dossier.resolve("mappings"))) {
            for (Path fichier : fichiers.toList()) {
                ObjectNode stub = (ObjectNode) JSON.readTree(fichier.toFile());
                ObjectNode reponse = (ObjectNode) stub.path("response");
                String type = reponse.path("headers").path("Content-Type").asString("application/json");
                reponse.putObject("headers").put("Content-Type", type);
                Files.writeString(fichier, JSON.writerWithDefaultPrettyPrinter().writeValueAsString(stub) + "\n");
            }
        }
    }
}
