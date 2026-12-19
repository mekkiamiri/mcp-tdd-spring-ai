package io.github.mekkiamiri.choixoutil.domaine;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;

import java.util.Map;

import org.junit.jupiter.api.Test;

class ExigenceTest {

    static final Exigence REMBOURSER = Exigence.appel("rembourser_billet").avecArgument("numero_billet", "B-2026-0042");

    @Test
    void le_meme_outil_avec_les_memes_arguments_respecte_l_exigence() {
        assertThat(REMBOURSER.respectee(Choix.outil("rembourser_billet", Map.of("numero_billet", "B-2026-0042"))))
                .isTrue();
    }

    @Test
    void un_autre_outil_ne_respecte_pas_l_exigence() {
        assertThat(REMBOURSER.respectee(Choix.outil("echanger_billet", Map.of("numero_billet", "B-2026-0042"))))
                .isFalse();
    }

    @Test
    void aucun_outil_ne_respecte_pas_l_exigence() {
        assertThat(REMBOURSER.respectee(Choix.aucun("Je ne peux pas."))).isFalse();
    }

    @Test
    void un_argument_different_ou_absent_ne_respecte_pas_l_exigence() {
        assertThat(REMBOURSER.respectee(Choix.outil("rembourser_billet", Map.of("numero_billet", "B-2026-0111"))))
                .isFalse();
        assertThat(REMBOURSER.respectee(Choix.outil("rembourser_billet", Map.of()))).isFalse();
    }

    @Test
    void les_arguments_se_comparent_en_texte_et_les_autres_sont_ignores() {
        Exigence exigence = Exigence.appel("chercher_match").avecArgument("places", 2);
        assertThat(exigence.respectee(Choix.outil("chercher_match", Map.of("places", "2", "langue", "fr")))).isTrue();
    }

    @Test
    void sans_argument_exige_seul_l_outil_compte() {
        assertThat(Exigence.appel("chercher_match").respectee(Choix.outil("chercher_match", Map.of("x", "y"))))
                .isTrue();
    }

    @Test
    void l_exigence_ne_change_pas_quand_on_ajoute_un_argument() {
        Exigence base = Exigence.appel("rembourser_billet");
        base.avecArgument("numero_billet", "B-1");
        assertThat(base.arguments()).isEmpty();
    }

    @Test
    void l_exigence_se_lit_comme_un_appel() {
        assertThat(REMBOURSER).hasToString("rembourser_billet(numero_billet=B-2026-0042)");
        assertThat(Exigence.appel("chercher_match")).hasToString("chercher_match()");
    }

    @Test
    void un_outil_vide_est_refuse() {
        assertThatIllegalArgumentException().isThrownBy(() -> Exigence.appel(" "))
                .withMessage("outil attendu vide");
    }
}
