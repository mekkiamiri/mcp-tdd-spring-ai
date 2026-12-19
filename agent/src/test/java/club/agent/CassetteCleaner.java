package club.agent;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.stream.Stream;

import tools.jackson.databind.json.JsonMapper;
import tools.jackson.databind.node.ObjectNode;

final class CassetteCleaner {

    private static final JsonMapper JSON = JsonMapper.builder().build();

    private CassetteCleaner() {
    }

    static void clean(Path mappings) throws IOException {
        List<Path> files;
        try (Stream<Path> list = Files.list(mappings)) {
            files = list.filter(f -> f.toString().endsWith(".json")).sorted().toList();
        }
        for (Path file : files) {
            ObjectNode mapping = (ObjectNode) JSON.readTree(file.toFile());
            ObjectNode response = (ObjectNode) mapping.get("response");
            String contentType = response.path("headers").path("Content-Type").asString("application/json");
            response.putObject("headers").put("Content-Type", contentType);
            ObjectNode body = (ObjectNode) JSON.readTree(response.get("body").asString());
            body.put("id", "msg_cassette_" + mapping.get("id").asString());
            response.put("body", JSON.writeValueAsString(body));
            JSON.writerWithDefaultPrettyPrinter().writeValue(file.toFile(), mapping);
        }
    }
}
