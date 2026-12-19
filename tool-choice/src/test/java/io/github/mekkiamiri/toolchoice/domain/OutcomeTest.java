package io.github.mekkiamiri.toolchoice.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;

import java.util.Collections;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Test;

class OutcomeTest {

    static final String REQUEST = "I want to return my ticket B-2026-0042, I'm sick.";
    static final Expectation REFUND = Expectation.call("refund_ticket").withArgument("ticket_number", "B-2026-0042");
    static final Choice GOOD = Choice.tool("refund_ticket", Map.of("ticket_number", "B-2026-0042"));
    static final Choice REFUSAL = Choice.none("I cannot refund this ticket.");

    @Test
    void four_compliant_out_of_five_meet_the_threshold() {
        Outcome outcome = Outcome.of(REQUEST, REFUND, new Threshold(4, 5), List.of(GOOD, GOOD, REFUSAL, GOOD, GOOD));
        assertThat(outcome.compliant()).isEqualTo(4);
        assertThat(outcome.met()).isTrue();
    }

    @Test
    void three_compliant_out_of_five_do_not_meet_the_threshold() {
        Outcome outcome = Outcome.of(REQUEST, REFUND, new Threshold(4, 5), List.of(GOOD, REFUSAL, REFUSAL, GOOD, GOOD));
        assertThat(outcome.compliant()).isEqualTo(3);
        assertThat(outcome.met()).isFalse();
    }

    @Test
    void the_failure_message_lists_each_choice_and_quotes_the_answer() {
        Outcome outcome = Outcome.of(REQUEST, REFUND, new Threshold(4, 5),
                List.of(REFUSAL, REFUSAL, Choice.tool("search_match", Map.of("competition", "cup")), REFUSAL, REFUSAL));
        assertThat(outcome.message()).isEqualTo("""
                insufficient tool choice for "I want to return my ticket B-2026-0042, I'm sick."
                expected: refund_ticket(ticket_number=B-2026-0042), at least 4 out of 5
                obtained: 0 out of 5
                  1. no tool: "I cannot refund this ticket."
                  2. no tool: "I cannot refund this ticket."
                  3. search_match(competition=cup)
                  4. no tool: "I cannot refund this ticket."
                  5. no tool: "I cannot refund this ticket.\"""");
    }

    @Test
    void the_summary_gives_the_count() {
        Outcome outcome = Outcome.of(REQUEST, REFUND, new Threshold(4, 5), List.of(GOOD, GOOD, GOOD, GOOD, REFUSAL));
        assertThat(outcome.summary()).isEqualTo("refund_ticket(ticket_number=B-2026-0042): 4 out of 5 (at least 4 out of 5)");
    }

    @Test
    void the_number_of_choices_must_equal_the_attempts() {
        assertThatIllegalArgumentException()
                .isThrownBy(() -> Outcome.of(REQUEST, REFUND, new Threshold(4, 5), List.of(GOOD, GOOD, GOOD)))
                .withMessage("5 attempts requested, 3 choices obtained");
    }

    @Test
    void the_choices_are_copied() {
        List<Choice> choices = new java.util.ArrayList<>(Collections.nCopies(5, GOOD));
        Outcome outcome = Outcome.of(REQUEST, REFUND, new Threshold(4, 5), choices);
        choices.clear();
        assertThat(outcome.choices()).hasSize(5);
    }
}
