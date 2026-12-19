package io.github.mekkiamiri.choixoutil.domaine;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;

import java.util.Collections;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Test;

class BilanTest {

    static final String DEMANDE = "Je veux rendre mon billet B-2026-0042, je suis malade.";
    static final Exigence REMBOURSER = Exigence.appel("rembourser_billet").avecArgument("numero_billet", "B-2026-0042");
    static final Choix BON = Choix.outil("rembourser_billet", Map.of("numero_billet", "B-2026-0042"));
    static final Choix REFUS = Choix.aucun("Je ne peux pas rembourser ce billet.");

    @Test
    void quatre_conformes_sur_cinq_tiennent_le_seuil() {
        Bilan bilan = Bilan.de(DEMANDE, REMBOURSER, new Seuil(4, 5), List.of(BON, BON, REFUS, BON, BON));
        assertThat(bilan.conformes()).isEqualTo(4);
        assertThat(bilan.tenu()).isTrue();
    }

    @Test
    void trois_conformes_sur_cinq_ne_tiennent_pas_le_seuil() {
        Bilan bilan = Bilan.de(DEMANDE, REMBOURSER, new Seuil(4, 5), List.of(BON, REFUS, REFUS, BON, BON));
        assertThat(bilan.conformes()).isEqualTo(3);
        assertThat(bilan.tenu()).isFalse();
    }

    @Test
    void le_message_d_echec_liste_chaque_choix_et_cite_la_reponse() {
        Bilan bilan = Bilan.de(DEMANDE, REMBOURSER, new Seuil(4, 5),
                List.of(REFUS, REFUS, Choix.outil("chercher_match", Map.of("competition", "coupe")), REFUS, REFUS));
        assertThat(bilan.message()).isEqualTo("""
                choix d'outil insuffisant pour « Je veux rendre mon billet B-2026-0042, je suis malade. »
                attendu : rembourser_billet(numero_billet=B-2026-0042), au moins 4 sur 5
                obtenu  : 0 sur 5
                  1. aucun outil : « Je ne peux pas rembourser ce billet. »
                  2. aucun outil : « Je ne peux pas rembourser ce billet. »
                  3. chercher_match(competition=coupe)
                  4. aucun outil : « Je ne peux pas rembourser ce billet. »
                  5. aucun outil : « Je ne peux pas rembourser ce billet. »""");
    }

    @Test
    void le_resume_donne_le_compte() {
        Bilan bilan = Bilan.de(DEMANDE, REMBOURSER, new Seuil(4, 5), List.of(BON, BON, BON, BON, REFUS));
        assertThat(bilan.resume()).isEqualTo("rembourser_billet(numero_billet=B-2026-0042) : 4 sur 5 (au moins 4 sur 5)");
    }

    @Test
    void le_nombre_de_choix_doit_egaler_les_rejeux() {
        assertThatIllegalArgumentException()
                .isThrownBy(() -> Bilan.de(DEMANDE, REMBOURSER, new Seuil(4, 5), List.of(BON, BON, BON)))
                .withMessage("5 rejeux demandés, 3 choix obtenus");
    }

    @Test
    void les_choix_sont_copies() {
        List<Choix> choix = new java.util.ArrayList<>(Collections.nCopies(5, BON));
        Bilan bilan = Bilan.de(DEMANDE, REMBOURSER, new Seuil(4, 5), choix);
        choix.clear();
        assertThat(bilan.choix()).hasSize(5);
    }
}
