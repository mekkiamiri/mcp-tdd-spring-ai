package io.github.mekkiamiri.choixoutil.domaine;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.LinkedHashMap;
import java.util.Map;

import org.junit.jupiter.api.Test;

class ChoixTest {

    @Test
    void un_choix_d_outil_se_lit_comme_un_appel() {
        Map<String, Object> arguments = new LinkedHashMap<>();
        arguments.put("numero_billet", "B-2026-0042");
        arguments.put("match_cible", "M-09");
        Choix choix = Choix.outil("echanger_billet", arguments);
        assertThat(choix.sansOutil()).isFalse();
        assertThat(choix).hasToString("echanger_billet(numero_billet=B-2026-0042, match_cible=M-09)");
    }

    @Test
    void aucun_outil_cite_la_reponse_du_modele() {
        Choix choix = Choix.aucun("Je ne peux pas rembourser.\nDésolé.");
        assertThat(choix.sansOutil()).isTrue();
        assertThat(choix.outil()).isNull();
        assertThat(choix).hasToString("aucun outil : « Je ne peux pas rembourser. Désolé. »");
    }

    @Test
    void une_longue_reponse_est_coupee_a_160_caracteres() {
        String longue = "a".repeat(200);
        assertThat(Choix.aucun(longue).toString()).isEqualTo("aucun outil : « " + "a".repeat(160) + "… »");
        assertThat(Choix.aucun("b".repeat(160)).toString()).isEqualTo("aucun outil : « " + "b".repeat(160) + " »");
    }

    @Test
    void les_arguments_sont_copies() {
        Map<String, Object> arguments = new LinkedHashMap<>(Map.of("a", "1"));
        Choix choix = Choix.outil("x", arguments);
        arguments.put("b", "2");
        assertThat(choix.arguments()).containsOnlyKeys("a");
        assertThat(Choix.aucun(null).reponse()).isEmpty();
        assertThat(Choix.aucun("r").arguments()).isEmpty();
    }
}
