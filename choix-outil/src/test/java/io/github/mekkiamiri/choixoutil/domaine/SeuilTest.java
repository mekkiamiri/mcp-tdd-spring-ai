package io.github.mekkiamiri.choixoutil.domaine;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class SeuilTest {

    @ParameterizedTest(name = "{0} sur {1}")
    @CsvSource({ "1,0", "0,5", "-1,5", "6,5" })
    void un_seuil_impossible_est_refuse(int attendus, int rejeux) {
        assertThatIllegalArgumentException().isThrownBy(() -> new Seuil(attendus, rejeux))
                .withMessage("seuil impossible : " + attendus + " sur " + rejeux);
    }

    @Test
    void les_bornes_sont_acceptees() {
        assertThat(new Seuil(1, 1).rejeux()).isEqualTo(1);
        assertThat(new Seuil(5, 5).attendus()).isEqualTo(5);
    }

    @Test
    void le_seuil_est_tenu_a_partir_du_nombre_attendu() {
        Seuil seuil = new Seuil(4, 5);
        assertThat(seuil.tenu(3)).isFalse();
        assertThat(seuil.tenu(4)).isTrue();
        assertThat(seuil.tenu(5)).isTrue();
    }

    @Test
    void le_seuil_se_lit_en_francais() {
        assertThat(new Seuil(4, 5)).hasToString("au moins 4 sur 5");
    }
}
