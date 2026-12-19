package exemple.club.domaine;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.Map;

import org.junit.jupiter.api.Test;

class ErreursLisiblesTest {

    static Billetterie billetterie() {
        Billetterie billetterie = new Billetterie();
        billetterie.acheter("B-2026-0042");
        return billetterie;
    }

    @Test
    void une_erreur_explicite_dit_au_modele_quel_outil_appeler_pour_trouver_le_match() {
        ServiceOutils outils = new ServiceOutils(VersionCatalogue.V1, billetterie(), StyleErreurs.EXPLICITES);

        assertThat(outils.appeler("echanger_billet", Map.of("numero_billet", "B-2026-0042", "match_cible", "demain")))
                .isEqualTo(new Reponse(true, "Match demain inconnu : utilisez chercher_match pour obtenir "
                        + "l'identifiant du match (par exemple M-07). Aucun échange effectué."));
        assertThat(outils.appeler("rembourser_billet", Map.of("numero_billet", "B-2026-0111")))
                .isEqualTo(new Reponse(true, "Billet B-2026-0111 inconnu : vérifiez le numéro auprès du supporter. "
                        + "Aucun remboursement effectué."));
    }

    @Test
    void une_erreur_vague_ne_dit_ni_la_cause_ni_la_suite() {
        ServiceOutils outils = new ServiceOutils(VersionCatalogue.V1, billetterie(), StyleErreurs.VAGUES);

        assertThat(outils.appeler("echanger_billet", Map.of("numero_billet", "B-2026-0042", "match_cible", "demain")))
                .isEqualTo(new Reponse(true, "Requête invalide."));
        assertThat(outils.appeler("rembourser_billet", Map.of("numero_billet", "B-2026-0111")))
                .isEqualTo(new Reponse(true, "Requête invalide."));
        assertThat(outils.appeler("rembourser_billet", Map.of("numero_billet", "B-2026-0042")))
                .isEqualTo(new Reponse(false, "Billet B-2026-0042 remboursé."));
    }

    @Test
    void le_style_d_erreur_se_choisit_par_son_nom() {
        assertThat(StyleErreurs.depuis("vagues")).isEqualTo(StyleErreurs.VAGUES);
        assertThat(StyleErreurs.depuis("EXPLICITES")).isEqualTo(StyleErreurs.EXPLICITES);
        assertThatThrownBy(() -> StyleErreurs.depuis("polies")).isInstanceOf(IllegalArgumentException.class);
    }
}
