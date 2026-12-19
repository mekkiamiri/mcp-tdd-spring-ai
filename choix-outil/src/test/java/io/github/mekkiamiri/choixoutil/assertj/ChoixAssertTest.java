package io.github.mekkiamiri.choixoutil.assertj;

import static io.github.mekkiamiri.choixoutil.assertj.ChoixAssertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;
import static org.assertj.core.api.Assertions.assertThatIllegalStateException;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Test;

import io.github.mekkiamiri.choixoutil.domaine.Bilan;
import io.github.mekkiamiri.choixoutil.domaine.Choix;
import io.github.mekkiamiri.choixoutil.junit.Demande;

class ChoixAssertTest {

    static final Choix BON = Choix.outil("rembourser_billet", Map.of("numero_billet", "B-1"));
    static final Choix REFUS = Choix.aucun("Non.");

    List<Integer> rejeuxDemandes = new ArrayList<>();

    Demande demande(List<Choix> choix) {
        return new Demande("malade", rejeux -> {
            rejeuxDemandes.add(rejeux);
            return choix.subList(0, rejeux);
        }, () -> "mode test");
    }

    @Test
    void le_seuil_tenu_passe_et_rend_le_bilan() {
        Bilan bilan = assertThat(demande(List.of(BON, BON, BON, BON, REFUS))).appelle("rembourser_billet")
                .avecArgument("numero_billet", "B-1").auMoins(4).sur(5);
        org.assertj.core.api.Assertions.assertThat(bilan.conformes()).isEqualTo(4);
        org.assertj.core.api.Assertions.assertThat(rejeuxDemandes).containsExactly(5);
    }

    @Test
    void le_seuil_manque_echoue_avec_le_bilan_et_le_contexte() {
        assertThatThrownBy(() -> assertThat(demande(Collections.nCopies(5, REFUS))).appelle("rembourser_billet")
                .auMoins(4).sur(5)).isInstanceOf(AssertionError.class)
                .hasMessageContaining("obtenu  : 0 sur 5")
                .hasMessageContaining("1. aucun outil : « Non. »")
                .hasMessageEndingWith("\nmode test");
    }

    @Test
    void un_argument_different_compte_comme_non_conforme() {
        assertThatThrownBy(() -> assertThat(demande(Collections.nCopies(5, BON))).appelle("rembourser_billet")
                .avecArgument("numero_billet", "B-2").auMoins(1).sur(5)).isInstanceOf(AssertionError.class)
                .hasMessageContaining("obtenu  : 0 sur 5");
    }

    @Test
    void un_pourcent_dans_la_reponse_ne_casse_pas_le_message() {
        Demande demande = new Demande("d", r -> Collections.nCopies(r, Choix.aucun("100 % refusé")), () -> "c");
        assertThatThrownBy(() -> assertThat(demande).appelle("x").auMoins(1).sur(1))
                .hasMessageContaining("« 100 % refusé »");
    }

    @Test
    void un_argument_sans_outil_est_refuse() {
        assertThatIllegalStateException().isThrownBy(() -> assertThat(demande(List.of(BON))).avecArgument("a", "b"))
                .withMessage("appelle(outil) d'abord, puis avecArgument");
        assertThatIllegalStateException().isThrownBy(() -> assertThat(demande(List.of(BON))).auMoins(1))
                .withMessage("appelle(outil) d'abord, puis auMoins");
    }

    @Test
    void un_seuil_impossible_est_refuse_avant_de_jouer() {
        assertThatIllegalArgumentException()
                .isThrownBy(() -> assertThat(demande(List.of(BON))).appelle("rembourser_billet").auMoins(6).sur(5))
                .withMessage("seuil impossible : 6 sur 5");
        org.assertj.core.api.Assertions.assertThat(rejeuxDemandes).isEmpty();
    }

    @Test
    void la_demande_garde_son_texte() {
        org.assertj.core.api.Assertions.assertThat(demande(List.of()).texte()).isEqualTo("malade");
        org.assertj.core.api.Assertions.assertThat(demande(List.of())).hasToString("« malade »");
    }
}
