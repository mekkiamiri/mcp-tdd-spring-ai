package io.github.mekkiamiri.toolchoice.storage;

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

import io.github.mekkiamiri.toolchoice.domain.Cassette;
import io.github.mekkiamiri.toolchoice.domain.CatalogFingerprint;
import io.github.mekkiamiri.toolchoice.domain.Choice;
import io.github.mekkiamiri.toolchoice.domain.Recording;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;
import tools.jackson.databind.node.ArrayNode;
import tools.jackson.databind.node.ObjectNode;

public final class CassetteStore {

    private static final JsonMapper JSON = JsonMapper.builder().build();

    private final Path directory;

    public CassetteStore(Path directory) {
        this.directory = directory;
    }

    public Path file(String name) {
        return directory.resolve(name + ".json");
    }

    public Cassette read(String name) {
        Path file = file(name);
        if (!Files.exists(file)) {
            return Cassette.empty();
        }
        JsonNode root = JSON.readTree(file.toFile());
        TreeMap<String, Recording> requests = new TreeMap<>();
        for (Map.Entry<String, JsonNode> request : root.path("requests").properties()) {
            JsonNode value = request.getValue();
            List<Choice> choices = new ArrayList<>();
            for (JsonNode element : value.path("choices")) {
                choices.add(readChoice(element));
            }
            requests.put(request.getKey(), new Recording(new CatalogFingerprint(value.path("fingerprint").asString()),
                    value.path("model").asString(), LocalDate.parse(value.path("date").asString()), choices));
        }
        return new Cassette(requests);
    }

    public void write(String name, Cassette cassette) {
        ObjectNode root = JSON.createObjectNode();
        ObjectNode requests = root.putObject("requests");
        cassette.requests().forEach((request, recording) -> {
            ObjectNode value = requests.putObject(request);
            value.put("fingerprint", recording.fingerprint().value());
            value.put("model", recording.model());
            value.put("date", recording.date().toString());
            ArrayNode choices = value.putArray("choices");
            recording.choices().forEach(c -> choices.add(writeChoice(c)));
        });
        try {
            Files.createDirectories(directory);
            Files.writeString(file(name), JSON.writerWithDefaultPrettyPrinter().writeValueAsString(root) + "\n",
                    StandardCharsets.UTF_8);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    private static Choice readChoice(JsonNode element) {
        if (element.path("tool").isNull() || element.path("tool").isMissingNode()) {
            return Choice.none(element.path("answer").asString(""));
        }
        Map<String, Object> arguments = new LinkedHashMap<>();
        for (Map.Entry<String, JsonNode> argument : element.path("arguments").properties()) {
            arguments.put(argument.getKey(), JSON.treeToValue(argument.getValue(), Object.class));
        }
        return Choice.tool(element.path("tool").asString(), arguments);
    }

    private static ObjectNode writeChoice(Choice choice) {
        ObjectNode element = JSON.createObjectNode();
        if (choice.noTool()) {
            element.putNull("tool");
            element.put("answer", choice.answer());
        } else {
            element.put("tool", choice.tool());
            element.set("arguments", JSON.valueToTree(choice.arguments()));
        }
        return element;
    }
}
