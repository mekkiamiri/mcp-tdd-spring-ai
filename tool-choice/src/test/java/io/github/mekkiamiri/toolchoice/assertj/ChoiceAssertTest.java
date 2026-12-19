package io.github.mekkiamiri.toolchoice.assertj;

import static io.github.mekkiamiri.toolchoice.assertj.ChoiceAssertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;
import static org.assertj.core.api.Assertions.assertThatIllegalStateException;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Test;

import io.github.mekkiamiri.toolchoice.domain.Choice;
import io.github.mekkiamiri.toolchoice.domain.Outcome;
import io.github.mekkiamiri.toolchoice.junit.Request;

class ChoiceAssertTest {

    static final Choice GOOD = Choice.tool("refund_ticket", Map.of("ticket_number", "B-1"));
    static final Choice REFUSAL = Choice.none("No.");

    List<Integer> requestedAttempts = new ArrayList<>();

    Request request(List<Choice> choices) {
        return new Request("sick", attempts -> {
            requestedAttempts.add(attempts);
            return choices.subList(0, attempts);
        }, () -> "test mode");
    }

    @Test
    void a_met_threshold_passes_and_returns_the_outcome() {
        Outcome outcome = assertThat(request(List.of(GOOD, GOOD, GOOD, GOOD, REFUSAL))).calls("refund_ticket")
                .withArgument("ticket_number", "B-1").atLeast(4).outOf(5);
        org.assertj.core.api.Assertions.assertThat(outcome.compliant()).isEqualTo(4);
        org.assertj.core.api.Assertions.assertThat(requestedAttempts).containsExactly(5);
    }

    @Test
    void a_missed_threshold_fails_with_the_outcome_and_the_context() {
        assertThatThrownBy(() -> assertThat(request(Collections.nCopies(5, REFUSAL))).calls("refund_ticket")
                .atLeast(4).outOf(5)).isInstanceOf(AssertionError.class)
                .hasMessageContaining("obtained: 0 out of 5")
                .hasMessageContaining("1. no tool: \"No.\"")
                .hasMessageEndingWith("\ntest mode");
    }

    @Test
    void a_different_argument_counts_as_non_compliant() {
        assertThatThrownBy(() -> assertThat(request(Collections.nCopies(5, GOOD))).calls("refund_ticket")
                .withArgument("ticket_number", "B-2").atLeast(1).outOf(5)).isInstanceOf(AssertionError.class)
                .hasMessageContaining("obtained: 0 out of 5");
    }

    @Test
    void a_percent_sign_in_the_answer_does_not_break_the_message() {
        Request request = new Request("d", r -> Collections.nCopies(r, Choice.none("100 % refused")), () -> "c");
        assertThatThrownBy(() -> assertThat(request).calls("x").atLeast(1).outOf(1))
                .hasMessageContaining("\"100 % refused\"");
    }

    @Test
    void an_argument_without_a_tool_is_refused() {
        assertThatIllegalStateException().isThrownBy(() -> assertThat(request(List.of(GOOD))).withArgument("a", "b"))
                .withMessage("calls(tool) first, then withArgument");
        assertThatIllegalStateException().isThrownBy(() -> assertThat(request(List.of(GOOD))).atLeast(1))
                .withMessage("calls(tool) first, then atLeast");
    }

    @Test
    void an_impossible_threshold_is_refused_before_playing() {
        assertThatIllegalArgumentException()
                .isThrownBy(() -> assertThat(request(List.of(GOOD))).calls("refund_ticket").atLeast(6).outOf(5))
                .withMessage("impossible threshold: 6 out of 5");
        org.assertj.core.api.Assertions.assertThat(requestedAttempts).isEmpty();
    }

    @Test
    void the_request_keeps_its_text() {
        org.assertj.core.api.Assertions.assertThat(request(List.of()).text()).isEqualTo("sick");
        org.assertj.core.api.Assertions.assertThat(request(List.of())).hasToString("\"sick\"");
    }
}
