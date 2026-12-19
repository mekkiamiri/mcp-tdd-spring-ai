package io.github.mekkiamiri.choixoutil.domaine;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Test;

class CassetteTest {

    static final String DEMANDE = "Je veux rendre mon billet B-2026-0042, je suis malade.";
    static final EmpreinteCatalogue V1 = new EmpreinteCatalogue("1".repeat(64));
    static final EmpreinteCatalogue V3 = new EmpreinteCatalogue("3".repeat(64));
    static final Choix BON = Choix.outil("rembourser_billet", Map.of("numero_billet", "B-2026-0042"));
    static final Choix REFUS = Choix.aucun("Non.");
    static final Enregistrement CINQ = new Enregistrement(V1, "claude-haiku-5-5", LocalDate.of(2026, 12, 14),
            List.of(BON, BON, BON, BON, REFUS));

    @Test
    void la_cassette_rend_les_choix_enregistres_sur_le_meme_catalogue() {
        Cassette cassette = Cassette.vide().avec(DEMANDE, CINQ);
        assertThat(cassette.choixPour(DEMANDE, V1, 5)).containsExactly(BON, BON, BON, BON, REFUS);
        assertThat(cassette.choixPour(DEMANDE, V1, 2)).containsExactly(BON, BON);
        assertThat(cassette.perimee(DEMANDE, V1)).isFalse();
    }

    @Test
    void un_catalogue_change_rend_la_cassette_perimee() {
        Cassette cassette = Cassette.vide().avec(DEMANDE, CINQ);
        assertThat(cassette.perimee(DEMANDE, V3)).isTrue();
        assertThatThrownBy(() -> cassette.choixPour(DEMANDE, V3, 5)).isInstanceOf(CassetteRefusee.class)
                .hasMessage("cassette périmée pour « " + DEMANDE + " » : la description des outils a changé depuis "
                        + "l'enregistrement (empreinte enregistrée 111111111111, catalogue actuel 333333333333). "
                        + "Relancez en mode reel (-Dchoix.mode=reel), relisez les choix, puis enregistrez "
                        + "(-Dchoix.mode=enregistrement).");
    }

    @Test
    void une_demande_absente_est_refusee() {
        assertThat(Cassette.vide().perimee(DEMANDE, V1)).isTrue();
        assertThatThrownBy(() -> Cassette.vide().choixPour(DEMANDE, V1, 5)).isInstanceOf(CassetteRefusee.class)
                .hasMessage("aucun choix enregistré pour « " + DEMANDE + " » : lancez -Dchoix.mode=enregistrement");
    }

    @Test
    void trop_peu_de_choix_enregistres_sont_refuses() {
        Cassette cassette = Cassette.vide().avec(DEMANDE, CINQ);
        assertThatThrownBy(() -> cassette.choixPour(DEMANDE, V1, 6)).isInstanceOf(CassetteRefusee.class)
                .hasMessage("la cassette contient 5 choix pour « " + DEMANDE + " », le test en demande 6 : "
                        + "lancez -Dchoix.mode=enregistrement");
    }

    @Test
    void ajouter_une_demande_ne_modifie_pas_la_cassette_d_origine_et_remplace_l_ancienne() {
        Cassette vide = Cassette.vide();
        Cassette une = vide.avec(DEMANDE, CINQ);
        Enregistrement nouveau = new Enregistrement(V3, "m", LocalDate.of(2026, 12, 15), List.of(REFUS));
        Cassette remplacee = une.avec(DEMANDE, nouveau);
        assertThat(vide.demandes()).isEmpty();
        assertThat(une.demandes()).containsEntry(DEMANDE, CINQ);
        assertThat(remplacee.demandes()).containsExactly(Map.entry(DEMANDE, nouveau));
    }

    @Test
    void les_demandes_sont_triees() {
        Cassette cassette = Cassette.vide().avec("b", CINQ).avec("a", CINQ);
        assertThat(cassette.demandes().keySet()).containsExactly("a", "b");
    }

    @Test
    void l_enregistrement_copie_ses_choix() {
        List<Choix> choix = new java.util.ArrayList<>(List.of(BON));
        Enregistrement enregistrement = new Enregistrement(V1, "m", LocalDate.of(2026, 12, 14), choix);
        choix.add(REFUS);
        assertThat(enregistrement.choix()).containsExactly(BON);
    }
}
