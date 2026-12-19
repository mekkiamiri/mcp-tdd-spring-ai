package example.club.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.Map;

import org.junit.jupiter.api.Test;

class ReadableErrorsTest {

    static TicketOffice office() {
        TicketOffice office = new TicketOffice();
        office.buy("B-2026-0042");
        return office;
    }

    @Test
    void an_explicit_error_tells_the_model_which_tool_to_call_to_find_the_match() {
        ToolService tools = new ToolService(CatalogVersion.V1, office(), ErrorStyle.EXPLICIT);

        assertThat(tools.call("exchange_ticket", Map.of("ticket_number", "B-2026-0042", "target_match", "tomorrow")))
                .isEqualTo(new ToolReply(true, "Match tomorrow unknown: use search_match to get "
                        + "the match identifier (for example M-07). No exchange made."));
        assertThat(tools.call("refund_ticket", Map.of("ticket_number", "B-2026-0111")))
                .isEqualTo(new ToolReply(true, "Ticket B-2026-0111 unknown: check the number with the fan. "
                        + "No refund made."));
    }

    @Test
    void a_vague_error_says_neither_the_cause_nor_the_next_step() {
        ToolService tools = new ToolService(CatalogVersion.V1, office(), ErrorStyle.VAGUE);

        assertThat(tools.call("exchange_ticket", Map.of("ticket_number", "B-2026-0042", "target_match", "tomorrow")))
                .isEqualTo(new ToolReply(true, "Invalid request."));
        assertThat(tools.call("refund_ticket", Map.of("ticket_number", "B-2026-0111")))
                .isEqualTo(new ToolReply(true, "Invalid request."));
        assertThat(tools.call("refund_ticket", Map.of("ticket_number", "B-2026-0042")))
                .isEqualTo(new ToolReply(false, "Ticket B-2026-0042 refunded."));
    }

    @Test
    void the_error_style_is_chosen_by_its_name() {
        assertThat(ErrorStyle.from("vague")).isEqualTo(ErrorStyle.VAGUE);
        assertThat(ErrorStyle.from("EXPLICIT")).isEqualTo(ErrorStyle.EXPLICIT);
        assertThatThrownBy(() -> ErrorStyle.from("polite")).isInstanceOf(IllegalArgumentException.class);
    }
}
