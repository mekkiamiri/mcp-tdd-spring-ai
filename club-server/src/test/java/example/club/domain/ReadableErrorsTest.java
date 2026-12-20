package example.club.domain;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

class ReadableErrorsTest {

    static TicketOffice office() {
        TicketOffice office = new TicketOffice();
        office.buy("B-2026-0042");
        return office;
    }

    @Test
    void an_explicit_error_tells_the_model_which_tool_to_call_to_find_the_match() {
        TicketOffice office = office();

        assertThat(ErrorStyle.EXPLICIT.apply(office.exchange("B-2026-0042", "tomorrow")))
                .isEqualTo(new ToolReply(true, "Match tomorrow unknown: use search_match to get "
                        + "the match identifier (for example M-07). No exchange made."));
        assertThat(ErrorStyle.EXPLICIT.apply(office.refund("B-2026-0111")))
                .isEqualTo(new ToolReply(true, "Ticket B-2026-0111 unknown: check the number with the fan. "
                        + "No refund made."));
    }

    @Test
    void a_vague_error_says_neither_the_cause_nor_the_next_step() {
        TicketOffice office = office();

        assertThat(ErrorStyle.VAGUE.apply(office.exchange("B-2026-0042", "tomorrow")))
                .isEqualTo(new ToolReply(true, "Invalid request."));
        assertThat(ErrorStyle.VAGUE.apply(office.refund("B-2026-0111")))
                .isEqualTo(new ToolReply(true, "Invalid request."));
        assertThat(ErrorStyle.VAGUE.apply(office.refund("B-2026-0042")))
                .isEqualTo(new ToolReply(false, "Ticket B-2026-0042 refunded."));
    }
}
