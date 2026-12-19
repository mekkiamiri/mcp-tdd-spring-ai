package tests.r8;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.platform.engine.discovery.DiscoverySelectors.selectClass;
import static org.junit.platform.testkit.engine.EventConditions.event;
import static org.junit.platform.testkit.engine.EventConditions.finishedWithFailure;
import static org.junit.platform.testkit.engine.EventConditions.test;
import static org.junit.platform.testkit.engine.TestExecutionResultConditions.message;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.junit.jupiter.api.Test;
import org.junit.platform.testkit.engine.EngineTestKit;
import org.junit.platform.testkit.engine.Events;
import org.springframework.context.ConfigurableApplicationContext;

import exemple.club.CompteurAppels;
import tests.commun.Club;
import tests.r7.ChoixOutilClubTest;

class CassettePerimeeTest {

    @Test
    void en_v1_les_11_choix_enregistres_sont_rejoues_sans_modele() {
        try (ConfigurableApplicationContext serveur = Club.demarrer("v1")) {
            Events evenements = rejouer(serveur);

            evenements.assertStatistics(s -> s.started(11).succeeded(11));
            assertThat(serveur.getBean(CompteurAppels.class).appelsOutil()).isZero();
        }
    }

    @ParameterizedTest(name = "{0}")
    @ValueSource(strings = { "v3", "v1-neutre", "v1.1-bis" })
    void tout_changement_du_catalogue_rend_la_cassette_perimee(String version) {
        try (ConfigurableApplicationContext serveur = Club.demarrer(version)) {
            Events evenements = rejouer(serveur);

            evenements.assertStatistics(s -> s.started(11).failed(11));
            evenements.assertThatEvents().haveExactly(1, event(test("le_supporter_malade_est_rembourse"),
                    finishedWithFailure(message(m -> m.startsWith("stale cassette for \"Je suis malade")))));
            assertThat(serveur.getBean(CompteurAppels.class).appelsOutil()).isZero();
        }
    }

    static Events rejouer(ConfigurableApplicationContext serveur) {
        return EngineTestKit.engine("junit-jupiter")
                .selectors(selectClass(ChoixOutilClubTest.class))
                .configurationParameter("toolchoice.server", Club.url(serveur) + "/mcp")
                .configurationParameter("toolchoice.mode", "replay")
                .configurationParameter("toolchoice.engine", MoteurInterdit.class.getName())
                .execute().testEvents();
    }
}
