package io.github.mekkiamiri.choixoutil.domaine;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;

import org.junit.jupiter.api.Test;

class ModeTest {

    @Test
    void sans_valeur_le_mode_est_le_rejeu() {
        assertThat(Mode.depuis(null)).isEqualTo(Mode.REJEU);
        assertThat(Mode.depuis(" ")).isEqualTo(Mode.REJEU);
    }

    @Test
    void les_trois_modes_se_lisent_sans_casse_ni_accent() {
        assertThat(Mode.depuis("rejeu")).isEqualTo(Mode.REJEU);
        assertThat(Mode.depuis("REEL")).isEqualTo(Mode.REEL);
        assertThat(Mode.depuis("réel")).isEqualTo(Mode.REEL);
        assertThat(Mode.depuis(" enregistrement ")).isEqualTo(Mode.ENREGISTREMENT);
    }

    @Test
    void un_mode_inconnu_est_refuse() {
        assertThatIllegalArgumentException().isThrownBy(() -> Mode.depuis("live"))
                .withMessage("mode inconnu : live (rejeu, reel ou enregistrement)");
    }

    @Test
    void seuls_reel_et_enregistrement_appellent_le_modele() {
        assertThat(Mode.REJEU.appelleLeModele()).isFalse();
        assertThat(Mode.REEL.appelleLeModele()).isTrue();
        assertThat(Mode.ENREGISTREMENT.appelleLeModele()).isTrue();
        assertThat(Mode.REEL).hasToString("reel");
    }
}
