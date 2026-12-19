package io.github.mekkiamiri.choixoutil.junit;

import static io.github.mekkiamiri.choixoutil.assertj.ChoixAssertions.assertThat;
import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.platform.engine.discovery.DiscoverySelectors.selectClass;
import static org.junit.platform.testkit.engine.EventConditions.event;
import static org.junit.platform.testkit.engine.EventConditions.finishedSuccessfully;
import static org.junit.platform.testkit.engine.EventConditions.finishedWithFailure;
import static org.junit.platform.testkit.engine.EventConditions.test;
import static org.junit.platform.testkit.engine.TestExecutionResultConditions.message;

import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ConditionEvaluationResult;
import org.junit.jupiter.api.extension.ExecutionCondition;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.api.extension.ExtensionContext;
import org.junit.jupiter.api.io.TempDir;
import org.junit.platform.testkit.engine.EngineExecutionResults;
import org.junit.platform.testkit.engine.EngineTestKit;

import io.github.mekkiamiri.choixoutil.domaine.Cassette;
import io.github.mekkiamiri.choixoutil.domaine.Choix;
import io.github.mekkiamiri.choixoutil.domaine.EmpreinteCatalogue;
import io.github.mekkiamiri.choixoutil.domaine.Enregistrement;
import io.github.mekkiamiri.choixoutil.mcp.LecteurCatalogue;
import io.github.mekkiamiri.choixoutil.mcp.ServeurTemoin;
import io.github.mekkiamiri.choixoutil.modele.ContexteModele;
import io.github.mekkiamiri.choixoutil.modele.FabriqueModele;
import io.github.mekkiamiri.choixoutil.modele.Modele;
import io.github.mekkiamiri.choixoutil.stockage.MagasinCassettes;
import tools.jackson.databind.json.JsonMapper;

class ExtensionChoixOutilTest {

    static final JsonMapper JSON = JsonMapper.builder().build();
    static final String MALADE = "Je suis malade, billet B-2026-0042.";
    static final Choix BON = Choix.outil("rembourser_billet", Map.of("numero_billet", "B-2026-0042"));
    static final Choix REFUS = Choix.aucun("Je ne peux pas rembourser ce billet.");
    static final String CATALOGUE_V1 = """
            {"tools":[{"name":"rembourser_billet","description":"Rembourse un billet acheté.",
              "inputSchema":{"type":"object","properties":{"numero_billet":{"type":"string"}}}}]}""";

    static final List<Choix> SCRIPT = new ArrayList<>();
    static final AtomicInteger CREATIONS = new AtomicInteger();
    static final AtomicInteger APPELS_EXECUTES = new AtomicInteger();
    static final AtomicBoolean APPELER_TEMOIN = new AtomicBoolean();
    static volatile ContexteModele dernierContexte;

    @TempDir
    Path dossier;

    ServeurTemoin serveur;
    EmpreinteCatalogue empreinte;

    @BeforeEach
    void demarrer() {
        serveur = ServeurTemoin.demarrer(JSON.readTree(CATALOGUE_V1));
        empreinte = EmpreinteCatalogue.de(new LecteurCatalogue(serveur.url()).outils());
        SCRIPT.clear();
        CREATIONS.set(0);
        APPELS_EXECUTES.set(0);
        APPELER_TEMOIN.set(false);
        dernierContexte = null;
    }

    @AfterEach
    void arreter() {
        serveur.close();
    }

    @Test
    void en_rejeu_la_cassette_qui_tient_le_seuil_passe_sans_creer_de_modele() {
        enregistrer(empreinte, List.of(BON, BON, BON, BON, REFUS));

        lancer("rejeu", ExempleRemboursement.class).testEvents()
                .assertThatEvents().haveExactly(1, event(test("le_supporter_malade_est_rembourse"), finishedSuccessfully()));

        assertThat(CREATIONS).hasValue(0);
    }

    @Test
    void en_rejeu_un_catalogue_change_rend_la_cassette_perimee_sans_modele() {
        enregistrer(new EmpreinteCatalogue("0".repeat(64)), Collections.nCopies(5, BON));

        lancer("rejeu", ExempleRemboursement.class).testEvents().assertThatEvents().haveExactly(1,
                event(test("le_supporter_malade_est_rembourse"), finishedWithFailure(
                        message(m -> m.startsWith("cassette périmée pour « " + MALADE + " »")
                                && m.contains("empreinte enregistrée 000000000000, catalogue actuel " + empreinte.abregee())))));

        assertThat(CREATIONS).hasValue(0);
    }

    @Test
    void sans_mode_le_rejeu_s_applique_et_une_demande_absente_est_signalee() {
        lancer(null, ExempleRemboursement.class).testEvents().assertThatEvents().haveExactly(1,
                event(test("le_supporter_malade_est_rembourse"),
                        finishedWithFailure(message(m -> m.startsWith("aucun choix enregistré pour « " + MALADE)))));
        assertThat(CREATIONS).hasValue(0);
    }

    @Test
    void en_reel_le_seuil_manque_echoue_avec_les_choix_et_la_reponse_sans_ecrire_de_cassette() {
        SCRIPT.addAll(Collections.nCopies(5, REFUS));

        lancer("reel", ExempleRemboursement.class).testEvents().assertThatEvents().haveExactly(1,
                event(test("le_supporter_malade_est_rembourse"), finishedWithFailure(message(m -> m.contains("obtenu  : 0 sur 5")
                        && m.contains("1. aucun outil : « Je ne peux pas rembourser ce billet. »")
                        && m.contains("mode reel, modèle modele-scripte, catalogue " + empreinte.abregee()
                                + ", tools/call reçus par le témoin : 0")))));

        assertThat(CREATIONS).hasValue(1);
        assertThat(Files.exists(dossier.resolve("ExempleRemboursement.json"))).isFalse();
    }

    @Test
    void en_reel_le_modele_parle_au_temoin_et_jamais_au_vrai_serveur() {
        SCRIPT.addAll(Collections.nCopies(5, BON));
        APPELER_TEMOIN.set(true);

        lancer("reel", ExempleRemboursement.class).testEvents().assertThatEvents()
                .haveExactly(1, event(test("le_supporter_malade_est_rembourse"), finishedSuccessfully()));

        assertThat(dernierContexte.serveurTemoin()).isNotEqualTo(serveur.url());
        assertThat(dernierContexte.systeme()).isEqualTo("Tu es l'assistant billetterie du club.");
        assertThat(dernierContexte.nomModele()).isEqualTo("modele-scripte");
        assertThat(dernierContexte.budget()).isEqualTo(0.25);
        assertThat(APPELS_EXECUTES).hasValue(5);
        assertThat(serveur.appelsOutil()).isZero();
    }

    @Test
    void en_enregistrement_la_cassette_est_ecrite_avec_l_empreinte_actuelle() {
        SCRIPT.addAll(List.of(BON, BON, BON, BON, BON));

        lancer("enregistrement", ExempleRemboursement.class).testEvents().assertThatEvents()
                .haveExactly(1, event(test("le_supporter_malade_est_rembourse"), finishedSuccessfully()));

        Cassette cassette = new MagasinCassettes(dossier).lire("ExempleRemboursement");
        Enregistrement enregistrement = cassette.demandes().get(MALADE);
        assertThat(enregistrement.empreinte()).isEqualTo(empreinte);
        assertThat(enregistrement.modele()).isEqualTo("modele-scripte");
        assertThat(enregistrement.date()).isEqualTo(LocalDate.now());
        assertThat(enregistrement.choix()).hasSize(5).containsOnly(BON);
    }

    @Test
    void en_enregistrement_les_autres_demandes_de_la_cassette_sont_gardees() {
        enregistrer(empreinte, List.of(REFUS), "autre demande");
        SCRIPT.addAll(Collections.nCopies(5, BON));

        lancer("enregistrement", ExempleRemboursement.class);

        assertThat(new MagasinCassettes(dossier).lire("ExempleRemboursement").demandes())
                .containsKeys("autre demande", MALADE);
    }

    @Test
    void le_journal_garde_chaque_passage_reel() throws Exception {
        SCRIPT.addAll(Collections.nCopies(5, BON));
        APPELER_TEMOIN.set(true);
        Path journal = dossier.resolve("journal/passages.jsonl");

        lancerAvecJournal("reel", journal);
        lancerAvecJournal("reel", journal);

        List<String> lignes = Files.readAllLines(journal);
        assertThat(lignes).hasSize(2);
        assertThat(JSON.readTree(lignes.getFirst()).path("demande").asString()).isEqualTo(MALADE);
        assertThat(JSON.readTree(lignes.getFirst()).path("mode").asString()).isEqualTo("reel");
        assertThat(JSON.readTree(lignes.getFirst()).path("conformes").asInt()).isEqualTo(5);
        assertThat(JSON.readTree(lignes.getFirst()).path("temoin_tools_call").asInt()).isEqualTo(5);
        assertThat(JSON.readTree(lignes.getFirst()).path("choix")).hasSize(5);
    }

    @Test
    void un_mode_inconnu_fait_echouer_le_test() {
        lancer("live", ExempleRemboursement.class).testEvents().assertThatEvents().haveExactly(1,
                event(test("le_supporter_malade_est_rembourse"),
                        finishedWithFailure(message(m -> m.endsWith(": mode inconnu : live (rejeu, reel ou enregistrement)")))));
    }

    @Test
    void sans_serveur_le_test_echoue_et_dit_quoi_faire() {
        EngineTestKit.engine("junit-jupiter").selectors(selectClass(ExempleRemboursement.class))
                .configurationParameter("choix.testkit", "oui").configurationParameter("choix.serveur", " ")
                .execute().testEvents().assertThatEvents().haveExactly(1, event(test("le_supporter_malade_est_rembourse"),
                        finishedWithFailure(message(m -> m.endsWith(": aucun serveur MCP : renseignez "
                                + "@ChoixOutil(serveur = \"…\") ou -Dchoix.serveur")))));
    }

    @Test
    void le_serveur_de_l_annotation_sert_par_defaut() {
        SCRIPT.addAll(Collections.nCopies(5, BON));
        EngineTestKit.engine("junit-jupiter").selectors(selectClass(ExempleServeurAnnote.class))
                .configurationParameter("choix.testkit", "oui").configurationParameter("choix.mode", "reel")
                .execute().testEvents().assertThatEvents().haveExactly(1, event(test("malade"),
                        finishedWithFailure(message(m -> m.startsWith("serveur MCP injoignable : http://127.0.0.1:1/mcp")))));
    }

    @Test
    void l_agent_ne_joue_rien_tant_que_sur_n_est_pas_appele() {
        EngineTestKit.engine("junit-jupiter").selectors(selectClass(ExempleSansMoteur.class))
                .configurationParameter("choix.testkit", "oui").configurationParameter("choix.mode", "reel")
                .configurationParameter("choix.serveur", serveur.url().toString())
                .configurationParameter("choix.cassettes", dossier.toString())
                .execute().testEvents().assertThatEvents().haveExactly(1, event(test("malade"), finishedSuccessfully()));
    }

    @Test
    void le_moteur_se_choisit_aussi_par_parametre() {
        SCRIPT.addAll(Collections.nCopies(1, BON));
        EngineTestKit.engine("junit-jupiter").selectors(selectClass(ExempleServeurAnnote.class))
                .configurationParameter("choix.testkit", "oui").configurationParameter("choix.mode", "reel")
                .configurationParameter("choix.serveur", serveur.url().toString())
                .configurationParameter("choix.moteur", MoteurInterdit.class.getName())
                .execute().testEvents().assertThatEvents().haveExactly(1, event(test("malade"),
                        finishedWithFailure(message("moteur interdit appelé"))));
        assertThat(CREATIONS).hasValue(0);
    }

    @Test
    void un_moteur_inconnu_est_signale() {
        EngineTestKit.engine("junit-jupiter").selectors(selectClass(ExempleServeurAnnote.class))
                .configurationParameter("choix.testkit", "oui").configurationParameter("choix.mode", "reel")
                .configurationParameter("choix.serveur", serveur.url().toString())
                .configurationParameter("choix.moteur", "exemple.Inexistant")
                .execute().testEvents().assertThatEvents().haveExactly(1, event(test("malade"),
                        finishedWithFailure(message(m -> m.endsWith(": moteur introuvable : exemple.Inexistant")))));
    }

    public static final class MoteurInterdit implements FabriqueModele {
        @Override
        public Modele creer(ContexteModele contexte) {
            throw new IllegalStateException("moteur interdit appelé");
        }
    }

    void enregistrer(EmpreinteCatalogue empreinteEnregistree, List<Choix> choix) {
        enregistrer(empreinteEnregistree, choix, MALADE);
    }

    void enregistrer(EmpreinteCatalogue empreinteEnregistree, List<Choix> choix, String demande) {
        new MagasinCassettes(dossier).ecrire("ExempleRemboursement", Cassette.vide().avec(demande,
                new Enregistrement(empreinteEnregistree, "modele-scripte", LocalDate.of(2026, 12, 14), choix)));
    }

    EngineExecutionResults lancer(String mode, Class<?> classe) {
        var kit = EngineTestKit.engine("junit-jupiter").selectors(selectClass(classe))
                .configurationParameter("choix.testkit", "oui")
                .configurationParameter("choix.serveur", serveur.url().toString())
                .configurationParameter("choix.cassettes", dossier.toString())
                .configurationParameter("choix.modele", "modele-scripte")
                .configurationParameter("choix.budget", "0.25");
        if (mode != null) {
            kit.configurationParameter("choix.mode", mode);
        }
        return kit.execute();
    }

    void lancerAvecJournal(String mode, Path journal) {
        EngineTestKit.engine("junit-jupiter").selectors(selectClass(ExempleRemboursement.class))
                .configurationParameter("choix.testkit", "oui").configurationParameter("choix.mode", mode)
                .configurationParameter("choix.serveur", serveur.url().toString())
                .configurationParameter("choix.cassettes", dossier.toString())
                .configurationParameter("choix.modele", "modele-scripte")
                .configurationParameter("choix.journal", journal.toString()).execute();
    }

    static final class SeulementDansTestkit implements ExecutionCondition {
        @Override
        public ConditionEvaluationResult evaluateExecutionCondition(ExtensionContext contexte) {
            return contexte.getConfigurationParameter("choix.testkit").isPresent()
                    ? ConditionEvaluationResult.enabled("testkit")
                    : ConditionEvaluationResult.disabled("lancé seulement par EngineTestKit");
        }
    }

    public static final class ModeleScripte implements FabriqueModele {
        @Override
        public Modele creer(ContexteModele contexte) {
            CREATIONS.incrementAndGet();
            dernierContexte = contexte;
            AtomicInteger rang = new AtomicInteger();
            return new Modele() {
                @Override
                public Choix choisir(String demande) {
                    if (APPELER_TEMOIN.get()) {
                        new TemoinAppele(contexte).appeler();
                    }
                    return SCRIPT.get(rang.getAndIncrement() % SCRIPT.size());
                }

                @Override
                public String nom() {
                    return contexte.nomModele();
                }
            };
        }
    }

    record TemoinAppele(ContexteModele contexte) {
        void appeler() {
            try {
                java.net.http.HttpClient.newHttpClient().send(java.net.http.HttpRequest.newBuilder(contexte.serveurTemoin())
                        .header("Content-Type", "application/json").header("Mcp-Method", "tools/call")
                        .header("MCP-Protocol-Version", "2026-07-28").POST(java.net.http.HttpRequest.BodyPublishers.ofString(
                                "{\"jsonrpc\":\"2.0\",\"id\":1,\"method\":\"tools/call\",\"params\":{\"name\":\"rembourser_billet\"}}"))
                        .build(), java.net.http.HttpResponse.BodyHandlers.ofString());
                APPELS_EXECUTES.incrementAndGet();
            } catch (Exception e) {
                throw new IllegalStateException(e);
            }
        }
    }

    @ExtendWith(SeulementDansTestkit.class)
    @ChoixOutil(systeme = "Tu es l'assistant billetterie du club.", moteur = ModeleScripte.class)
    static class ExempleRemboursement {
        @Test
        void le_supporter_malade_est_rembourse(Agent agent) {
            assertThat(agent.demande(MALADE)).appelle("rembourser_billet").avecArgument("numero_billet", "B-2026-0042")
                    .auMoins(4).sur(5);
        }
    }

    @ExtendWith(SeulementDansTestkit.class)
    @ChoixOutil(serveur = "http://127.0.0.1:1/mcp", moteur = ModeleScripte.class)
    static class ExempleServeurAnnote {
        @Test
        void malade(Agent agent) {
            assertThat(agent.demande(MALADE)).appelle("rembourser_billet").auMoins(1).sur(1);
        }
    }

    @ExtendWith(SeulementDansTestkit.class)
    @ChoixOutil
    static class ExempleSansMoteur {
        @Test
        void malade(Agent agent) {
            org.assertj.core.api.Assertions.assertThat(agent).isNotNull();
        }
    }
}
