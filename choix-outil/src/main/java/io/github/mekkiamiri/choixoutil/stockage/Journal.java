package io.github.mekkiamiri.choixoutil.stockage;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.time.OffsetDateTime;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

import io.github.mekkiamiri.choixoutil.domaine.Choix;
import tools.jackson.databind.json.JsonMapper;
import tools.jackson.databind.node.ArrayNode;
import tools.jackson.databind.node.ObjectNode;

public final class Journal {

    private static final JsonMapper JSON = JsonMapper.builder().build();

    private final Path fichier;

    public Journal(Path fichier) {
        this.fichier = fichier;
    }

    public void ajouter(Map<String, Object> champs) {
        ObjectNode ligne = JSON.createObjectNode();
        ligne.put("horodatage", OffsetDateTime.now().truncatedTo(ChronoUnit.SECONDS).toString());
        new TreeMap<>(champs).forEach((cle, valeur) -> {
            if (valeur instanceof List<?> liste) {
                ArrayNode tableau = ligne.putArray(cle);
                liste.forEach(element -> tableau.add(element instanceof Choix choix ? choix(choix) : JSON.valueToTree(element)));
            } else {
                ligne.set(cle, JSON.valueToTree(valeur));
            }
        });
        try {
            if (fichier.getParent() != null) {
                Files.createDirectories(fichier.getParent());
            }
            Files.writeString(fichier, JSON.writeValueAsString(ligne) + "\n", StandardCharsets.UTF_8,
                    StandardOpenOption.CREATE, StandardOpenOption.APPEND);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    private static ObjectNode choix(Choix choix) {
        ObjectNode element = JSON.createObjectNode();
        element.put("outil", choix.outil());
        element.set("arguments", JSON.valueToTree(choix.arguments()));
        element.put("reponse", choix.reponse());
        return element;
    }
}
