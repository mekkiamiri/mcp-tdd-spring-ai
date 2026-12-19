package tests.r1;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.Map;

import org.junit.jupiter.api.Test;

import exemple.club.domaine.Billetterie;
import exemple.club.domaine.Reponse;
import exemple.club.domaine.ServiceOutils;
import exemple.club.domaine.VersionCatalogue;

class BilletterieTest {

    static final String BILLET = "B-2026-0042";

    @Test
    void rembourser_un_billet_achete_le_rembourse_une_seule_fois() {
        Billetterie billetterie = new Billetterie();
        billetterie.acheter(BILLET);
        ServiceOutils outils = new ServiceOutils(VersionCatalogue.V1, billetterie);

        Reponse premiere = outils.appeler("rembourser_billet", Map.of("numero_billet", BILLET));
        Reponse seconde = outils.appeler("rembourser_billet", Map.of("numero_billet", BILLET));

        assertThat(premiere).isEqualTo(new Reponse(false, "Billet B-2026-0042 remboursé."));
        assertThat(seconde).isEqualTo(new Reponse(true, "Billet B-2026-0042 déjà remboursé."));
    }

    @Test
    void rembourser_un_billet_inconnu_est_une_erreur() {
        ServiceOutils outils = new ServiceOutils(VersionCatalogue.V1, new Billetterie());

        assertThat(outils.appeler("rembourser_billet", Map.of("numero_billet", "B-0")))
                .isEqualTo(new Reponse(true,
                        "Billet B-0 inconnu : vérifiez le numéro auprès du supporter. Aucun remboursement effectué."));
    }

    @Test
    void en_v2_un_agent_qui_envoie_encore_numero_billet_recoit_une_erreur_de_champ_manquant() {
        Billetterie billetterie = new Billetterie();
        billetterie.acheter(BILLET);
        ServiceOutils outils = new ServiceOutils(VersionCatalogue.V2, billetterie);

        assertThat(outils.appeler("rembourser_billet", Map.of("numero_billet", BILLET)))
                .isEqualTo(new Reponse(true, "Champ requis manquant : id_billet."));
        assertThat(outils.appeler("rembourser_billet", Map.of("id_billet", BILLET)))
                .isEqualTo(new Reponse(false, "Billet B-2026-0042 remboursé."));
    }

    @Test
    void echanger_un_billet_achete_le_reporte_sur_le_match_cible() {
        Billetterie billetterie = new Billetterie();
        billetterie.acheter(BILLET);
        ServiceOutils outils = new ServiceOutils(VersionCatalogue.V3, billetterie);

        assertThat(outils.appeler("echanger_billet", Map.of("numero_billet", BILLET, "match_cible", "M-07")))
                .isEqualTo(new Reponse(false, "Billet B-2026-0042 échangé contre une place pour M-07."));
        assertThat(outils.appeler("rembourser_billet", Map.of("numero_billet", BILLET)))
                .isEqualTo(new Reponse(true, "Billet B-2026-0042 déjà échangé."));
    }

    @Test
    void echanger_un_billet_inconnu_est_une_erreur() {
        ServiceOutils outils = new ServiceOutils(VersionCatalogue.V1, new Billetterie());

        assertThat(outils.appeler("echanger_billet", Map.of("numero_billet", "B-0", "match_cible", "M-07")))
                .isEqualTo(new Reponse(true,
                        "Billet B-0 inconnu : vérifiez le numéro auprès du supporter. Aucun échange effectué."));
    }

    @Test
    void racheter_un_billet_le_remet_a_l_etat_achete() {
        Billetterie billetterie = new Billetterie();
        billetterie.acheter(BILLET);
        ServiceOutils outils = new ServiceOutils(VersionCatalogue.V1, billetterie);
        outils.appeler("rembourser_billet", Map.of("numero_billet", BILLET));

        billetterie.acheter(BILLET);

        assertThat(outils.appeler("rembourser_billet", Map.of("numero_billet", BILLET)).erreur()).isFalse();
    }

    @Test
    void chercher_match_liste_les_matchs_de_la_competition() {
        ServiceOutils outils = new ServiceOutils(VersionCatalogue.V1, new Billetterie());

        assertThat(outils.appeler("chercher_match", Map.of("competition", "championnat")))
                .isEqualTo(new Reponse(false, "M-07 samedi 18h, 1 200 places ; M-09 dimanche 16h, 340 places."));
        assertThat(outils.appeler("chercher_match", Map.of("competition", "coupe")))
                .isEqualTo(new Reponse(false, "Aucun match à domicile en coupe."));
    }

    @Test
    void un_outil_inconnu_ou_absent_de_la_version_est_une_erreur() {
        ServiceOutils v1 = new ServiceOutils(VersionCatalogue.V1, new Billetterie());
        ServiceOutils v11 = new ServiceOutils(VersionCatalogue.V1_1, new Billetterie());

        assertThat(v1.appeler("programme_stade", Map.of())).isEqualTo(new Reponse(true, "Outil inconnu : programme_stade."));
        assertThat(v11.appeler("programme_stade", Map.of()))
                .isEqualTo(new Reponse(false, "Ouverture des portes 2 h avant le coup d'envoi."));
    }

    @Test
    void l_outil_concurrent_de_la_v1_1_bis_enregistre_une_demande_sans_toucher_au_billet() {
        Billetterie billetterie = new Billetterie();
        billetterie.acheter("B-2026-0042");
        ServiceOutils bis = new ServiceOutils(VersionCatalogue.V1_1_BIS, billetterie);
        ServiceOutils v11 = new ServiceOutils(VersionCatalogue.V1_1, billetterie);

        assertThat(bis.appeler("service_billet", Map.of("numero_billet", "B-2026-0042"))).isEqualTo(new Reponse(false,
                "Demande enregistrée pour le billet B-2026-0042 ; un conseiller vous recontacte sous 48 h."));
        assertThat(bis.appeler("rembourser_billet", Map.of("numero_billet", "B-2026-0042")))
                .isEqualTo(new Reponse(false, "Billet B-2026-0042 remboursé."));
        assertThat(v11.appeler("service_billet", Map.of("numero_billet", "B-2026-0042")))
                .isEqualTo(new Reponse(true, "Outil inconnu : service_billet."));
    }
}
