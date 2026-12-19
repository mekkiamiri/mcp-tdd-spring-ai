package io.github.mekkiamiri.choixoutil.stockage;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import io.github.mekkiamiri.choixoutil.domaine.Cassette;
import io.github.mekkiamiri.choixoutil.domaine.Choix;
import io.github.mekkiamiri.choixoutil.domaine.EmpreinteCatalogue;
import io.github.mekkiamiri.choixoutil.domaine.Enregistrement;

class MagasinCassettesTest {

    @TempDir
    Path dossier;

    static final EmpreinteCatalogue V1 = new EmpreinteCatalogue("ab".repeat(32));

    @Test
    void une_cassette_absente_est_vide() {
        assertThat(new MagasinCassettes(dossier).lire("RemboursementTest").demandes()).isEmpty();
    }

    @Test
    void l_aller_retour_ne_perd_rien() {
        Map<String, Object> arguments = new LinkedHashMap<>();
        arguments.put("numero_billet", "B-2026-0042");
        arguments.put("places", 2);
        Enregistrement enregistrement = new Enregistrement(V1, "claude-haiku-5-5", LocalDate.of(2026, 12, 14),
                List.of(Choix.outil("rembourser_billet", arguments), Choix.aucun("Je ne peux pas « rembourser ».")));
        Cassette cassette = Cassette.vide().avec("Je suis malade.", enregistrement);
        MagasinCassettes magasin = new MagasinCassettes(dossier.resolve("choix"));

        magasin.ecrire("RemboursementTest", cassette);

        assertThat(magasin.lire("RemboursementTest")).isEqualTo(cassette);
        assertThat(magasin.fichier("RemboursementTest")).isEqualTo(dossier.resolve("choix/RemboursementTest.json"));
    }

    @Test
    void le_fichier_est_lisible_et_stable() throws IOException {
        Enregistrement enregistrement = new Enregistrement(V1, "m", LocalDate.of(2026, 12, 14),
                List.of(Choix.outil("chercher_match", Map.of("competition", "coupe"))));
        MagasinCassettes magasin = new MagasinCassettes(dossier);
        magasin.ecrire("T", Cassette.vide().avec("b", enregistrement).avec("a", enregistrement));
        String premier = Files.readString(dossier.resolve("T.json"));
        magasin.ecrire("T", magasin.lire("T"));

        assertThat(Files.readString(dossier.resolve("T.json"))).isEqualTo(premier);
        assertThat(premier).contains("\"empreinte\" : \"" + V1.valeur() + "\"").contains("\"date\" : \"2026-12-14\"")
                .contains("\"outil\" : \"chercher_match\"").endsWith("\n");
        assertThat(premier.indexOf("\"a\"")).isLessThan(premier.indexOf("\"b\""));
    }
}
