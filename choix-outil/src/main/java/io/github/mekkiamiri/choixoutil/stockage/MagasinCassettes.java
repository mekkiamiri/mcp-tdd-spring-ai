package io.github.mekkiamiri.choixoutil.stockage;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

import io.github.mekkiamiri.choixoutil.domaine.Cassette;
import io.github.mekkiamiri.choixoutil.domaine.Choix;
import io.github.mekkiamiri.choixoutil.domaine.EmpreinteCatalogue;
import io.github.mekkiamiri.choixoutil.domaine.Enregistrement;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;
import tools.jackson.databind.node.ArrayNode;
import tools.jackson.databind.node.ObjectNode;

public final class MagasinCassettes {

    private static final JsonMapper JSON = JsonMapper.builder().build();

    private final Path dossier;

    public MagasinCassettes(Path dossier) {
        this.dossier = dossier;
    }

    public Path fichier(String nom) {
        return dossier.resolve(nom + ".json");
    }

    public Cassette lire(String nom) {
        Path fichier = fichier(nom);
        if (!Files.exists(fichier)) {
            return Cassette.vide();
        }
        JsonNode racine = JSON.readTree(fichier.toFile());
        TreeMap<String, Enregistrement> demandes = new TreeMap<>();
        for (Map.Entry<String, JsonNode> demande : racine.path("demandes").properties()) {
            JsonNode valeur = demande.getValue();
            List<Choix> choix = new ArrayList<>();
            for (JsonNode element : valeur.path("choix")) {
                choix.add(lireChoix(element));
            }
            demandes.put(demande.getKey(), new Enregistrement(new EmpreinteCatalogue(valeur.path("empreinte").asString()),
                    valeur.path("modele").asString(), LocalDate.parse(valeur.path("date").asString()), choix));
        }
        return new Cassette(demandes);
    }

    public void ecrire(String nom, Cassette cassette) {
        ObjectNode racine = JSON.createObjectNode();
        ObjectNode demandes = racine.putObject("demandes");
        cassette.demandes().forEach((demande, enregistrement) -> {
            ObjectNode valeur = demandes.putObject(demande);
            valeur.put("empreinte", enregistrement.empreinte().valeur());
            valeur.put("modele", enregistrement.modele());
            valeur.put("date", enregistrement.date().toString());
            ArrayNode choix = valeur.putArray("choix");
            enregistrement.choix().forEach(c -> choix.add(ecrireChoix(c)));
        });
        try {
            Files.createDirectories(dossier);
            Files.writeString(fichier(nom), JSON.writerWithDefaultPrettyPrinter().writeValueAsString(racine) + "\n",
                    StandardCharsets.UTF_8);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    private static Choix lireChoix(JsonNode element) {
        if (element.path("outil").isNull() || element.path("outil").isMissingNode()) {
            return Choix.aucun(element.path("reponse").asString(""));
        }
        Map<String, Object> arguments = new LinkedHashMap<>();
        for (Map.Entry<String, JsonNode> argument : element.path("arguments").properties()) {
            arguments.put(argument.getKey(), JSON.treeToValue(argument.getValue(), Object.class));
        }
        return Choix.outil(element.path("outil").asString(), arguments);
    }

    private static ObjectNode ecrireChoix(Choix choix) {
        ObjectNode element = JSON.createObjectNode();
        if (choix.sansOutil()) {
            element.putNull("outil");
            element.put("reponse", choix.reponse());
        } else {
            element.put("outil", choix.outil());
            element.set("arguments", JSON.valueToTree(choix.arguments()));
        }
        return element;
    }
}
