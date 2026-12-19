package io.github.mekkiamiri.toolchoice.storage;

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

import io.github.mekkiamiri.toolchoice.domain.Choice;
import tools.jackson.databind.json.JsonMapper;
import tools.jackson.databind.node.ArrayNode;
import tools.jackson.databind.node.ObjectNode;

public final class RunLog {

    private static final JsonMapper JSON = JsonMapper.builder().build();

    private final Path file;

    public RunLog(Path file) {
        this.file = file;
    }

    public void append(Map<String, Object> fields) {
        ObjectNode line = JSON.createObjectNode();
        line.put("timestamp", OffsetDateTime.now().truncatedTo(ChronoUnit.SECONDS).toString());
        new TreeMap<>(fields).forEach((key, value) -> {
            if (value instanceof List<?> list) {
                ArrayNode array = line.putArray(key);
                list.forEach(element -> array.add(element instanceof Choice choice ? choice(choice) : JSON.valueToTree(element)));
            } else {
                line.set(key, JSON.valueToTree(value));
            }
        });
        try {
            if (file.getParent() != null) {
                Files.createDirectories(file.getParent());
            }
            Files.writeString(file, JSON.writeValueAsString(line) + "\n", StandardCharsets.UTF_8,
                    StandardOpenOption.CREATE, StandardOpenOption.APPEND);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    private static ObjectNode choice(Choice choice) {
        ObjectNode element = JSON.createObjectNode();
        element.put("tool", choice.tool());
        element.set("arguments", JSON.valueToTree(choice.arguments()));
        element.put("answer", choice.answer());
        return element;
    }
}
