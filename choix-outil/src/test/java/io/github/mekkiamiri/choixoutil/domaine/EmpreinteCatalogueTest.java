package io.github.mekkiamiri.choixoutil.domaine;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;

import java.util.List;

import org.junit.jupiter.api.Test;

class EmpreinteCatalogueTest {

    static final String SCHEMA = "{\"properties\":{\"numero_billet\":{\"type\":\"string\"}},\"type\":\"object\"}";
    static final OutilDecrit CHERCHER = new OutilDecrit("chercher_match", "Cherche les prochains matchs.", "{}");
    static final OutilDecrit REMBOURSER_V1 = new OutilDecrit("rembourser_billet",
            "Rembourse un billet acheté. À utiliser quand le supporter ne peut plus venir au match.", SCHEMA);
    static final OutilDecrit REMBOURSER_V3 = new OutilDecrit("rembourser_billet",
            "Rembourse un billet acheté. Réservé aux matchs annulés par le club.", SCHEMA);

    @Test
    void l_ordre_des_outils_ne_change_pas_l_empreinte() {
        assertThat(EmpreinteCatalogue.de(List.of(CHERCHER, REMBOURSER_V1)))
                .isEqualTo(EmpreinteCatalogue.de(List.of(REMBOURSER_V1, CHERCHER)));
    }

    @Test
    void une_description_changee_change_l_empreinte() {
        assertThat(EmpreinteCatalogue.de(List.of(CHERCHER, REMBOURSER_V1)))
                .isNotEqualTo(EmpreinteCatalogue.de(List.of(CHERCHER, REMBOURSER_V3)));
    }

    @Test
    void un_schema_change_change_l_empreinte() {
        OutilDecrit autreSchema = new OutilDecrit(REMBOURSER_V1.nom(), REMBOURSER_V1.description(), "{}");
        assertThat(EmpreinteCatalogue.de(List.of(REMBOURSER_V1))).isNotEqualTo(EmpreinteCatalogue.de(List.of(autreSchema)));
    }

    @Test
    void un_nom_change_change_l_empreinte() {
        OutilDecrit renomme = new OutilDecrit("rendre_billet", REMBOURSER_V1.description(), SCHEMA);
        assertThat(EmpreinteCatalogue.de(List.of(REMBOURSER_V1))).isNotEqualTo(EmpreinteCatalogue.de(List.of(renomme)));
    }

    @Test
    void les_champs_ne_se_melangent_pas() {
        OutilDecrit a = new OutilDecrit("ab", "c", "{}");
        OutilDecrit b = new OutilDecrit("a", "bc", "{}");
        assertThat(EmpreinteCatalogue.de(List.of(a))).isNotEqualTo(EmpreinteCatalogue.de(List.of(b)));
    }

    @Test
    void l_empreinte_est_un_sha256_connu() {
        assertThat(EmpreinteCatalogue.de(List.of()).valeur())
                .isEqualTo("e3b0c44298fc1c149afbf4c8996fb92427ae41e4649b934ca495991b7852b855");
        assertThat(EmpreinteCatalogue.de(List.of(CHERCHER)).valeur()).hasSize(64).matches("[0-9a-f]{64}");
    }

    @Test
    void la_forme_abregee_garde_12_caracteres() {
        assertThat(EmpreinteCatalogue.de(List.of()).abregee()).isEqualTo("e3b0c44298fc");
        assertThat(EmpreinteCatalogue.de(List.of())).hasToString("e3b0c44298fc");
    }

    @Test
    void une_valeur_qui_n_est_pas_un_sha256_est_refusee() {
        assertThatIllegalArgumentException().isThrownBy(() -> new EmpreinteCatalogue("abc"))
                .withMessage("empreinte invalide : abc");
        assertThatIllegalArgumentException().isThrownBy(() -> new EmpreinteCatalogue(null));
        assertThat(new EmpreinteCatalogue("A".repeat(64)).valeur()).isEqualTo("a".repeat(64));
    }
}
