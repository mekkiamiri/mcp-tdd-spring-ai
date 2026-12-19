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

class RejeuAgentTest {

    static final boolean ENREGISTRER = Boolean.getBoolean("enregistrer");
    static final String BILLET = "B-2026-0071";
    static final String DEMANDE = "Bonjour, j'ai le billet " + BILLET + " pour le match de championnat de samedi, "
            + "mais je ne peux pas venir. Je voudrais l'échanger contre le match de dimanche.";

    static final Path CASSETTE = Path.of("src/test/resources/cassette-agent");

    WireMockServer cassette;

    static Path copie() {
        try {
            Path dossier = Path.of("target", "cassette-agent-" + System.nanoTime());
            Files.createDirectories(dossier.resolve("mappings"));
            try (Stream<Path> fichiers = Files.list(CASSETTE.resolve("mappings"))) {
                for (Path fichier : fichiers.filter(f -> f.toString().endsWith(".json")).toList()) {
                    Files.copy(fichier, dossier.resolve("mappings").resolve(fichier.getFileName()));
                }
            }
            return dossier;
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    @BeforeEach
    void ouvrirLaCassette() {
        cassette = new WireMockServer(options().dynamicPort().usingFilesUnderDirectory(
                ENREGISTRER ? CASSETTE.toString() : copie().toString()));
        cassette.start();
    }

    @AfterEach
    void fermerLaCassette() {
        cassette.stop();
    }

    EtatAgent lancer(String catalogue, ChatModel modele) throws Exception {
        try (ServeurClub serveur = ServeurClub.demarrer(catalogue, BILLET); ClubMcp club = ClubMcp.connecter(serveur.url())) {
            return AgentEchange.compiler(modele, club.outils(), new MemorySaver())
                    .invoke(Map.of(EtatAgent.DEMANDE, DEMANDE), RunnableConfig.builder().threadId("rejeu").build())
                    .orElseThrow();
        }
    }

    @Test
    void l_agent_rejoue_sa_trajectoire_sans_appeler_le_modele() throws Exception {
        if (ENREGISTRER) {
            cassette.startRecording(recordSpec().forTarget(System.getenv("ANTHROPIC_BASE_URL"))
                    .extractTextBodiesOver(10_000_000).matchRequestBodyWithEqualToJson(false, false));
        }
        ChatModel modele = ModeleHaiku.creer(cassette.baseUrl(), ENREGISTRER ? null : "rejeu-sans-cle");

        EtatAgent fin = lancer("v1", modele);

        if (ENREGISTRER) {
            cassette.stopRecording();
            NettoyageCassette.nettoyer(CASSETTE.resolve("mappings"));
        }
        assertThat(fin.trajectoire()).containsExactly("chercher_match", "echanger_billet");
        assertThat(fin.appels().getLast().resultat()).contains(BILLET + " échangé contre une place pour M-09");
        assertThat(cassette.findAllUnmatchedRequests()).isEmpty();
        assertThat(cassette.getAllServeEvents()).hasSize(3);
    }

    @Test
    void la_cassette_est_perimee_quand_une_description_du_catalogue_change() {
        assumeFalse(ENREGISTRER);
        ChatModel modele = ModeleHaiku.creer(cassette.baseUrl(), "rejeu-sans-cle");

        assertThatThrownBy(() -> lancer("v1-neutre", modele)).isInstanceOf(Exception.class);
        assertThat(cassette.findAllUnmatchedRequests()).isNotEmpty();
    }
}
