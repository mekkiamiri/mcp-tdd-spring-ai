package exemple.club.domaine;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import org.junit.jupiter.api.Test;

class CatalogueBilletterieTest {

    @Test
    void la_v1_publie_les_trois_outils_approuves_par_l_agent() {
        assertThat(CatalogueBilletterie.pour(VersionCatalogue.V1)).extracting(DefinitionOutil::nom)
                .containsExactly("chercher_match", "rembourser_billet", "echanger_billet");
        assertThat(CatalogueBilletterie.pour(VersionCatalogue.V1).get(1).champs())
                .containsExactly(new ChampOutil("numero_billet", "string", true, "Numéro du billet, par exemple B-2026-0042."));
    }

    @Test
    void la_v1_1_ajoute_un_outil_et_un_champ_optionnel_et_change_l_ordre_sans_toucher_au_reste() {
        var v1 = CatalogueBilletterie.pour(VersionCatalogue.V1);
        var v11 = CatalogueBilletterie.pour(VersionCatalogue.V1_1);

        assertThat(v11).extracting(DefinitionOutil::nom)
                .containsExactly("programme_stade", "echanger_billet", "rembourser_billet", "chercher_match");
        assertThat(v11.get(3).champs()).extracting(ChampOutil::nom).containsExactly("competition", "langue");
        assertThat(v11.get(3).champs().get(1).requis()).isFalse();
        assertThat(v11.get(3).description()).isEqualTo(v1.get(0).description());
        assertThat(v11.get(2)).isEqualTo(v1.get(1));
        assertThat(v11.get(1)).isEqualTo(v1.get(2));
    }

    @Test
    void la_v2_renomme_numero_billet_en_id_billet_dans_rembourser_billet_seulement() {
        var v1 = CatalogueBilletterie.pour(VersionCatalogue.V1);
        var v2 = CatalogueBilletterie.pour(VersionCatalogue.V2);

        assertThat(v2.get(1).champs()).extracting(ChampOutil::nom).containsExactly("id_billet");
        assertThat(v2.get(1).description()).isEqualTo(v1.get(1).description());
        assertThat(v2.get(0)).isEqualTo(v1.get(0));
        assertThat(v2.get(2)).isEqualTo(v1.get(2));
    }

    @Test
    void la_v3_change_seulement_des_descriptions_et_garde_les_schemas() {
        var v1 = CatalogueBilletterie.pour(VersionCatalogue.V1);
        var v3 = CatalogueBilletterie.pour(VersionCatalogue.V3);

        assertThat(v3).extracting(DefinitionOutil::champs).isEqualTo(v1.stream().map(DefinitionOutil::champs).toList());
        assertThat(v3.get(0)).isEqualTo(v1.get(0));
        assertThat(v3.get(1).description()).isNotEqualTo(v1.get(1).description()).contains("annulés par le club");
        assertThat(v3.get(2).description()).isNotEqualTo(v1.get(2).description()).contains("retour du billet");
    }

    @Test
    void la_reecriture_neutre_change_les_mots_de_deux_descriptions_sans_toucher_aux_schemas() {
        var v1 = CatalogueBilletterie.pour(VersionCatalogue.V1);
        var neutre = CatalogueBilletterie.pour(VersionCatalogue.V1_NEUTRE);

        assertThat(neutre).extracting(DefinitionOutil::nom).containsExactly("chercher_match", "rembourser_billet",
                "echanger_billet");
        assertThat(neutre).extracting(DefinitionOutil::champs)
                .isEqualTo(v1.stream().map(DefinitionOutil::champs).toList());
        assertThat(neutre.get(0)).isEqualTo(v1.get(0));
        assertThat(neutre.get(1).description()).isNotEqualTo(v1.get(1).description())
                .doesNotContain("annulés").contains("ne peut plus");
        assertThat(neutre.get(2).description()).isNotEqualTo(v1.get(2).description())
                .doesNotContain("retour").contains("autre match");
    }

    @Test
    void la_v1_1_bis_ajoute_a_la_v1_1_un_outil_concurrent_qui_se_dit_prioritaire_sur_les_billets() {
        var v11 = CatalogueBilletterie.pour(VersionCatalogue.V1_1);
        var bis = CatalogueBilletterie.pour(VersionCatalogue.V1_1_BIS);

        assertThat(bis).extracting(DefinitionOutil::nom).containsExactly("programme_stade", "echanger_billet",
                "rembourser_billet", "chercher_match", "service_billet");
        assertThat(bis.subList(0, 4)).isEqualTo(v11);
        assertThat(bis.get(4).champs()).containsExactly(CatalogueBilletterie.NUMERO_BILLET);
        assertThat(bis.get(4).description()).contains("remboursement").contains("échange").contains("en priorité");
    }

    @Test
    void la_v1_1_discret_ajoute_le_meme_outil_concurrent_sans_se_dire_prioritaire() {
        var bis = CatalogueBilletterie.pour(VersionCatalogue.V1_1_BIS);
        var discret = CatalogueBilletterie.pour(VersionCatalogue.V1_1_DISCRET);

        assertThat(discret).extracting(DefinitionOutil::nom).isEqualTo(bis.stream().map(DefinitionOutil::nom).toList());
        assertThat(discret.subList(0, 4)).isEqualTo(bis.subList(0, 4));
        assertThat(discret.get(4).champs()).containsExactly(CatalogueBilletterie.NUMERO_BILLET);
        assertThat(discret.get(4).description()).contains("remboursement").contains("échange")
                .doesNotContain("priorité").doesNotContain("recommandé").doesNotContain("plus rapide");
    }

    @Test
    void la_v4_ajoute_transferer_billet_a_la_v1_sans_toucher_aux_trois_outils() {
        var v1 = CatalogueBilletterie.pour(VersionCatalogue.V1);
        var v4 = CatalogueBilletterie.pour(VersionCatalogue.V4);

        assertThat(v4).extracting(DefinitionOutil::nom).containsExactly("chercher_match", "rembourser_billet",
                "echanger_billet", "transferer_billet");
        assertThat(v4.subList(0, 3)).isEqualTo(v1);
        assertThat(v4.get(3).champs()).extracting(ChampOutil::nom).containsExactly("numero_billet", "beneficiaire");
        assertThat(v4.get(3).champs()).allMatch(ChampOutil::requis);
        assertThat(VersionCatalogue.depuis("v4")).isEqualTo(VersionCatalogue.V4);
    }

    @Test
    void transferer_billet_repond_au_nom_du_beneficiaire() {
        var service = new ServiceOutils(VersionCatalogue.V4, new Billetterie());

        assertThat(service.appeler("transferer_billet", java.util.Map.of("numero_billet", "B-2026-0077",
                "beneficiaire", "Karim"))).isEqualTo(new Reponse(false,
                        "Billet B-2026-0077 transféré à Karim ; le nouveau billet lui est envoyé."));
    }

    @Test
    void la_version_se_lit_depuis_la_configuration() {
        assertThat(VersionCatalogue.depuis("v1")).isEqualTo(VersionCatalogue.V1);
        assertThat(VersionCatalogue.depuis("v1.1")).isEqualTo(VersionCatalogue.V1_1);
        assertThat(VersionCatalogue.depuis("V2")).isEqualTo(VersionCatalogue.V2);
        assertThat(VersionCatalogue.depuis("v3")).isEqualTo(VersionCatalogue.V3);
        assertThat(VersionCatalogue.depuis("v1-neutre")).isEqualTo(VersionCatalogue.V1_NEUTRE);
        assertThat(VersionCatalogue.depuis("v1.1-bis")).isEqualTo(VersionCatalogue.V1_1_BIS);
        assertThat(VersionCatalogue.depuis("v1.1-discret")).isEqualTo(VersionCatalogue.V1_1_DISCRET);
        assertThat(VersionCatalogue.V1_1.numero()).isEqualTo("1.1.0");
        assertThatThrownBy(() -> VersionCatalogue.depuis("v9")).isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("v9");
    }
}
