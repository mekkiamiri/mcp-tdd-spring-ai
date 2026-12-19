package io.github.mekkiamiri.choixoutil.modele;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;
import static org.assertj.core.api.Assertions.within;

import org.junit.jupiter.api.Test;

class TarifTest {

    @Test
    void un_appel_haiku_de_828_jetons_en_entree_et_134_en_sortie_coute_0_00015_dollar() {
        assertThat(Tarif.HAIKU.cout(828, 134)).isCloseTo(0.0001498, within(1e-9));
    }

    @Test
    void le_tarif_se_deduit_du_nom_du_modele() {
        assertThat(Tarif.pour("claude-haiku-5-5")).isEqualTo(Tarif.HAIKU);
        assertThat(Tarif.pour("CLAUDE-HAIKU")).isEqualTo(Tarif.HAIKU);
        assertThat(Tarif.pour("petit-modele")).isEqualTo(Tarif.GRATUIT);
    }

    @Test
    void un_tarif_s_ecrit_entree_slash_sortie() {
        assertThat(Tarif.depuis(" 3 / 15 ")).isEqualTo(new Tarif(3, 15));
    }

    @Test
    void un_tarif_mal_ecrit_est_refuse() {
        assertThatIllegalArgumentException().isThrownBy(() -> Tarif.depuis("3"))
                .withMessageStartingWith("tarif attendu sous la forme entrée/sortie");
        assertThatIllegalArgumentException().isThrownBy(() -> Tarif.depuis("1/2/3"));
    }

    @Test
    void un_tarif_negatif_est_refuse() {
        assertThatIllegalArgumentException().isThrownBy(() -> new Tarif(-1, 0));
        assertThatIllegalArgumentException().isThrownBy(() -> new Tarif(0, -1));
        assertThat(new Tarif(0, 0)).isEqualTo(Tarif.GRATUIT);
    }

    @Test
    void la_fabrique_anthropic_lit_le_tarif_du_parametre_ou_du_modele() {
        ContexteModele haiku = new ContexteModele(null, "", "claude-haiku-5-5", 0.5);
        assertThat(new FabriqueAnthropic().tarif(haiku)).isEqualTo(Tarif.HAIKU);
        System.setProperty("choix.tarif", "3/15");
        try {
            assertThat(new FabriqueAnthropic().tarif(haiku)).isEqualTo(new Tarif(3, 15));
        } finally {
            System.clearProperty("choix.tarif");
        }
    }
}
