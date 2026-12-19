package club.agent;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.stream.Stream;

import tools.jackson.databind.json.JsonMapper;
import tools.jackson.databind.node.ObjectNode;

final class NettoyageCassette {

    private static final JsonMapper JSON = JsonMapper.builder().build();

    private NettoyageCassette() {
    }

    static void nettoyer(Path mappings) throws IOException {
        List<Path> fichiers;
        try (Stream<Path> liste = Files.list(mappings)) {
            fichiers = liste.filter(f -> f.toString().endsWith(".json")).sorted().toList();
        }
        for (Path fichier : fichiers) {
            ObjectNode mapping = (ObjectNode) JSON.readTree(fichier.toFile());
            ObjectNode reponse = (ObjectNode) mapping.get("response");
            String typeContenu = reponse.path("headers").path("Content-Type").asString("application/json");
            reponse.putObject("headers").put("Content-Type", typeContenu);
            ObjectNode corps = (ObjectNode) JSON.readTree(reponse.get("body").asString());
            corps.put("id", "msg_cassette_" + mapping.get("id").asString());
            reponse.put("body", JSON.writeValueAsString(corps));
            JSON.writerWithDefaultPrettyPrinter().writeValue(fichier.toFile(), mapping);
        }
    }
}
