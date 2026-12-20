package example.club;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;

import org.junit.jupiter.api.Test;

import example.club.domain.ErrorStyle;
import example.club.domain.TicketOffice;
import io.modelcontextprotocol.modern.McpSchema;

class TicketingToolsTest {

    final CallCounter counter = new CallCounter();
    final TicketOffice office = new TicketOffice();

    TicketingTools tools(ErrorStyle style) {
        office.buy("B-2026-0042");
        return new TicketingTools(office, new ToolResponses(counter, new TicketingProperties(List.of(), style)));
    }

    static String text(McpSchema.CallToolResult result) {
        return ((McpSchema.TextContent) result.content().getFirst()).text();
    }

    @Test
    void refund_ticket_delegates_to_the_ticket_office_and_counts_the_call() {
        McpSchema.CallToolResult result = tools(ErrorStyle.EXPLICIT).refund("B-2026-0042");

        assertThat(result.isError()).isFalse();
        assertThat(text(result)).isEqualTo("Ticket B-2026-0042 refunded.");
        assertThat(counter.toolCalls()).isEqualTo(1);
    }

    @Test
    void a_missing_argument_is_a_tool_error_that_names_the_field() {
        TicketingTools tools = tools(ErrorStyle.EXPLICIT);

        assertThat(tools.refund(null)).satisfies(r -> {
            assertThat(r.isError()).isTrue();
            assertThat(text(r)).isEqualTo("Missing required field: ticket_number.");
        });
        assertThat(text(tools.exchange("B-2026-0042", null))).isEqualTo("Missing required field: target_match.");
        assertThat(text(tools.exchange(null, null))).isEqualTo("Missing required field: ticket_number.");
        assertThat(text(tools.searchMatch(null))).isEqualTo("Missing required field: competition.");
        assertThat(counter.toolCalls()).isEqualTo(4);
    }

    @Test
    void exchange_ticket_and_search_match_delegate_to_the_ticket_office() {
        TicketingTools tools = tools(ErrorStyle.EXPLICIT);

        assertThat(text(tools.searchMatch("league")))
                .isEqualTo("M-07 Saturday 6 pm, 1,200 seats; M-09 Sunday 4 pm, 340 seats.");
        assertThat(text(tools.exchange("B-2026-0042", "M-07")))
                .isEqualTo("Ticket B-2026-0042 exchanged for a seat at M-07.");
    }

    @Test
    void the_vague_style_hides_the_cause_of_every_error_but_not_the_successes() {
        TicketingTools tools = tools(ErrorStyle.VAGUE);

        assertThat(text(tools.refund(null))).isEqualTo("Invalid request.");
        assertThat(text(tools.refund("B-0"))).isEqualTo("Invalid request.");
        assertThat(tools.refund("B-0").isError()).isTrue();
        assertThat(text(tools.refund("B-2026-0042"))).isEqualTo("Ticket B-2026-0042 refunded.");
    }
}
