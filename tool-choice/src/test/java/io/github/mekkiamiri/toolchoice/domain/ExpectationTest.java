package io.github.mekkiamiri.toolchoice.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;

import java.util.Map;

import org.junit.jupiter.api.Test;

class ExpectationTest {

    static final Expectation REFUND = Expectation.call("refund_ticket").withArgument("ticket_number", "B-2026-0042");

    @Test
    void the_same_tool_with_the_same_arguments_meets_the_expectation() {
        assertThat(REFUND.metBy(Choice.tool("refund_ticket", Map.of("ticket_number", "B-2026-0042"))))
                .isTrue();
    }

    @Test
    void another_tool_does_not_meet_the_expectation() {
        assertThat(REFUND.metBy(Choice.tool("exchange_ticket", Map.of("ticket_number", "B-2026-0042"))))
                .isFalse();
    }

    @Test
    void no_tool_does_not_meet_the_expectation() {
        assertThat(REFUND.metBy(Choice.none("I cannot."))).isFalse();
    }

    @Test
    void a_different_or_missing_argument_does_not_meet_the_expectation() {
        assertThat(REFUND.metBy(Choice.tool("refund_ticket", Map.of("ticket_number", "B-2026-0111"))))
                .isFalse();
        assertThat(REFUND.metBy(Choice.tool("refund_ticket", Map.of()))).isFalse();
    }

    @Test
    void arguments_are_compared_as_text_and_the_others_are_ignored() {
        Expectation expectation = Expectation.call("search_match").withArgument("seats", 2);
        assertThat(expectation.metBy(Choice.tool("search_match", Map.of("seats", "2", "language", "fr")))).isTrue();
    }

    @Test
    void without_an_expected_argument_only_the_tool_counts() {
        assertThat(Expectation.call("search_match").metBy(Choice.tool("search_match", Map.of("x", "y"))))
                .isTrue();
    }

    @Test
    void the_expectation_does_not_change_when_an_argument_is_added() {
        Expectation base = Expectation.call("refund_ticket");
        base.withArgument("ticket_number", "B-1");
        assertThat(base.arguments()).isEmpty();
    }

    @Test
    void the_expectation_reads_like_a_call() {
        assertThat(REFUND).hasToString("refund_ticket(ticket_number=B-2026-0042)");
        assertThat(Expectation.call("search_match")).hasToString("search_match()");
    }

    @Test
    void an_empty_tool_is_refused() {
        assertThatIllegalArgumentException().isThrownBy(() -> Expectation.call(" "))
                .withMessage("empty expected tool");
    }
}
