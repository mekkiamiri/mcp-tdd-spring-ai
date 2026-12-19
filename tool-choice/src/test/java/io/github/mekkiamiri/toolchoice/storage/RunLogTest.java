package io.github.mekkiamiri.toolchoice.storage;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import io.github.mekkiamiri.toolchoice.domain.Choice;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

class RunLogTest {

    @TempDir
    Path directory;

    @Test
    void each_choice_is_written_with_its_tool_its_arguments_and_the_quoted_answer() throws IOException {
        Path file = directory.resolve("runs/log.jsonl");
        Map<String, Object> fields = new LinkedHashMap<>();
        fields.put("compliant", 1);
        fields.put("choices", List.of(Choice.tool("refund_ticket", Map.of("ticket_number", "B-2026-0042")),
                Choice.none("Reserved for matches cancelled by the club.")));

        new RunLog(file).append(fields);

        JsonNode line = JsonMapper.builder().build().readTree(Files.readAllLines(file).getFirst());
        assertThat(line.path("compliant").asInt()).isEqualTo(1);
        assertThat(line.path("choices").get(0).path("tool").asString()).isEqualTo("refund_ticket");
        assertThat(line.path("choices").get(0).path("arguments").path("ticket_number").asString()).isEqualTo("B-2026-0042");
        assertThat(line.path("choices").get(1).path("tool").isNull()).isTrue();
        assertThat(line.path("choices").get(1).path("answer").asString()).isEqualTo("Reserved for matches cancelled by the club.");
    }

    @Test
    void a_list_that_is_not_made_of_choices_is_written_as_is_and_lines_are_appended() throws IOException {
        Path file = directory.resolve("log.jsonl");
        RunLog log = new RunLog(file);

        log.append(Map.of("tools", List.of("refund_ticket", "exchange_ticket")));
        log.append(Map.of("tools", List.of("search_match")));

        List<String> lines = Files.readAllLines(file);
        assertThat(lines).hasSize(2);
        JsonNode first = JsonMapper.builder().build().readTree(lines.getFirst());
        assertThat(first.path("tools").get(1).asString()).isEqualTo("exchange_ticket");
        assertThat(first.path("timestamp").asString()).isNotBlank();
    }
}
