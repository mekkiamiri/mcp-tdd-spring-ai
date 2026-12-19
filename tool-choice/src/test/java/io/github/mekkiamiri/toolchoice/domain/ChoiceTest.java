package io.github.mekkiamiri.toolchoice.domain;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.LinkedHashMap;
import java.util.Map;

import org.junit.jupiter.api.Test;

class ChoiceTest {

    @Test
    void a_tool_choice_reads_like_a_call() {
        Map<String, Object> arguments = new LinkedHashMap<>();
        arguments.put("ticket_number", "B-2026-0042");
        arguments.put("target_match", "M-09");
        Choice choice = Choice.tool("exchange_ticket", arguments);
        assertThat(choice.noTool()).isFalse();
        assertThat(choice).hasToString("exchange_ticket(ticket_number=B-2026-0042, target_match=M-09)");
    }

    @Test
    void no_tool_quotes_the_answer_of_the_model() {
        Choice choice = Choice.none("I cannot refund.\nSorry.");
        assertThat(choice.noTool()).isTrue();
        assertThat(choice.tool()).isNull();
        assertThat(choice).hasToString("no tool: \"I cannot refund. Sorry.\"");
    }

    @Test
    void a_longAnsweranswer_is_cut_at_160_characters() {
        String longAnswer = "a".repeat(200);
        assertThat(Choice.none(longAnswer).toString()).isEqualTo("no tool: \"" + "a".repeat(160) + "…\"");
        assertThat(Choice.none("b".repeat(160)).toString()).isEqualTo("no tool: \"" + "b".repeat(160) + "\"");
    }

    @Test
    void the_arguments_are_copied() {
        Map<String, Object> arguments = new LinkedHashMap<>(Map.of("a", "1"));
        Choice choice = Choice.tool("x", arguments);
        arguments.put("b", "2");
        assertThat(choice.arguments()).containsOnlyKeys("a");
        assertThat(Choice.none(null).answer()).isEmpty();
        assertThat(Choice.none("r").arguments()).isEmpty();
    }
}
