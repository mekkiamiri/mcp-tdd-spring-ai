package io.github.mekkiamiri.choixoutil.stockage;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import io.github.mekkiamiri.choixoutil.domaine.Choix;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

class JournalTest {

    @TempDir
    Path dossier;

    @Test
    void chaque_choix_est_ecrit_avec_son_outil_ses_arguments_et_la_reponse_citee() throws IOException {
        Path fichier = dossier.resolve("passages/journal.jsonl");
        Map<String, Object> champs = new LinkedHashMap<>();
        champs.put("conformes", 1);
        champs.put("choix", List.of(Choix.outil("rembourser_billet", Map.of("numero_billet", "B-2026-0042")),
                Choix.aucun("Réservé aux matchs annulés par le club.")));

        new Journal(fichier).ajouter(champs);

        JsonNode ligne = JsonMapper.builder().build().readTree(Files.readAllLines(fichier).getFirst());
        assertThat(ligne.path("conformes").asInt()).isEqualTo(1);
        assertThat(ligne.path("choix").get(0).path("outil").asString()).isEqualTo("rembourser_billet");
        assertThat(ligne.path("choix").get(0).path("arguments").path("numero_billet").asString()).isEqualTo("B-2026-0042");
        assertThat(ligne.path("choix").get(1).path("outil").isNull()).isTrue();
        assertThat(ligne.path("choix").get(1).path("reponse").asString()).isEqualTo("Réservé aux matchs annulés par le club.");
    }

    @Test
    void une_liste_qui_n_est_pas_faite_de_choix_est_ecrite_telle_quelle_et_les_lignes_s_ajoutent() throws IOException {
        Path fichier = dossier.resolve("journal.jsonl");
        Journal journal = new Journal(fichier);

        journal.ajouter(Map.of("outils", List.of("rembourser_billet", "echanger_billet")));
        journal.ajouter(Map.of("outils", List.of("chercher_match")));

        List<String> lignes = Files.readAllLines(fichier);
        assertThat(lignes).hasSize(2);
        JsonNode premiere = JsonMapper.builder().build().readTree(lignes.getFirst());
        assertThat(premiere.path("outils").get(1).asString()).isEqualTo("echanger_billet");
        assertThat(premiere.path("horodatage").asString()).isNotBlank();
    }
}
