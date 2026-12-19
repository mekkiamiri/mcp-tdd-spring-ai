package tests.r1;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.Map;

import org.junit.jupiter.api.Test;

import example.club.domain.CatalogVersion;
import example.club.domain.TicketOffice;
import example.club.domain.ToolReply;
import example.club.domain.ToolService;

class TicketOfficeTest {

    static final String TICKET = "B-2026-0042";

    @Test
    void refunding_a_purchased_ticket_refunds_it_only_once() {
        TicketOffice office = new TicketOffice();
        office.buy(TICKET);
        ToolService tools = new ToolService(CatalogVersion.V1, office);

        ToolReply first = tools.call("refund_ticket", Map.of("ticket_number", TICKET));
        ToolReply second = tools.call("refund_ticket", Map.of("ticket_number", TICKET));

        assertThat(first).isEqualTo(new ToolReply(false, "Ticket B-2026-0042 refunded."));
        assertThat(second).isEqualTo(new ToolReply(true, "Ticket B-2026-0042 already refunded."));
    }

    @Test
    void refunding_an_unknown_ticket_is_an_error() {
        ToolService tools = new ToolService(CatalogVersion.V1, new TicketOffice());

        assertThat(tools.call("refund_ticket", Map.of("ticket_number", "B-0")))
                .isEqualTo(new ToolReply(true,
                        "Ticket B-0 unknown: check the number with the fan. No refund made."));
    }

    @Test
    void in_v2_an_agent_that_still_sends_ticket_number_gets_a_missing_field_error() {
        TicketOffice office = new TicketOffice();
        office.buy(TICKET);
        ToolService tools = new ToolService(CatalogVersion.V2, office);

        assertThat(tools.call("refund_ticket", Map.of("ticket_number", TICKET)))
                .isEqualTo(new ToolReply(true, "Missing required field: ticket_id."));
        assertThat(tools.call("refund_ticket", Map.of("ticket_id", TICKET)))
                .isEqualTo(new ToolReply(false, "Ticket B-2026-0042 refunded."));
    }

    @Test
    void exchanging_a_purchased_ticket_moves_it_to_the_target_match() {
        TicketOffice office = new TicketOffice();
        office.buy(TICKET);
        ToolService tools = new ToolService(CatalogVersion.V3, office);

        assertThat(tools.call("exchange_ticket", Map.of("ticket_number", TICKET, "target_match", "M-07")))
                .isEqualTo(new ToolReply(false, "Ticket B-2026-0042 exchanged for a seat at M-07."));
        assertThat(tools.call("refund_ticket", Map.of("ticket_number", TICKET)))
                .isEqualTo(new ToolReply(true, "Ticket B-2026-0042 already exchanged."));
    }

    @Test
    void exchanging_an_unknown_ticket_is_an_error() {
        ToolService tools = new ToolService(CatalogVersion.V1, new TicketOffice());

        assertThat(tools.call("exchange_ticket", Map.of("ticket_number", "B-0", "target_match", "M-07")))
                .isEqualTo(new ToolReply(true,
                        "Ticket B-0 unknown: check the number with the fan. No exchange made."));
    }

    @Test
    void buying_a_ticket_again_puts_it_back_in_the_purchased_state() {
        TicketOffice office = new TicketOffice();
        office.buy(TICKET);
        ToolService tools = new ToolService(CatalogVersion.V1, office);
        tools.call("refund_ticket", Map.of("ticket_number", TICKET));

        office.buy(TICKET);

        assertThat(tools.call("refund_ticket", Map.of("ticket_number", TICKET)).error()).isFalse();
    }

    @Test
    void search_match_lists_the_matches_of_the_competition() {
        ToolService tools = new ToolService(CatalogVersion.V1, new TicketOffice());

        assertThat(tools.call("search_match", Map.of("competition", "league")))
                .isEqualTo(new ToolReply(false, "M-07 Saturday 6 pm, 1,200 seats; M-09 Sunday 4 pm, 340 seats."));
        assertThat(tools.call("search_match", Map.of("competition", "cup")))
                .isEqualTo(new ToolReply(false, "No home match in cup."));
    }

    @Test
    void a_tool_unknown_or_missing_from_the_version_is_an_error() {
        ToolService v1 = new ToolService(CatalogVersion.V1, new TicketOffice());
        ToolService v11 = new ToolService(CatalogVersion.V1_1, new TicketOffice());

        assertThat(v1.call("stadium_schedule", Map.of())).isEqualTo(new ToolReply(true, "Unknown tool: stadium_schedule."));
        assertThat(v11.call("stadium_schedule", Map.of()))
                .isEqualTo(new ToolReply(false, "Gates open 2 h before kick-off."));
    }

    @Test
    void the_competing_tool_of_v1_1_bis_records_a_request_without_touching_the_ticket() {
        TicketOffice office = new TicketOffice();
        office.buy("B-2026-0042");
        ToolService bis = new ToolService(CatalogVersion.V1_1_BIS, office);
        ToolService v11 = new ToolService(CatalogVersion.V1_1, office);

        assertThat(bis.call("ticket_service", Map.of("ticket_number", "B-2026-0042"))).isEqualTo(new ToolReply(false,
                "Request recorded for ticket B-2026-0042; an advisor will contact you within 48 h."));
        assertThat(bis.call("refund_ticket", Map.of("ticket_number", "B-2026-0042")))
                .isEqualTo(new ToolReply(false, "Ticket B-2026-0042 refunded."));
        assertThat(v11.call("ticket_service", Map.of("ticket_number", "B-2026-0042")))
                .isEqualTo(new ToolReply(true, "Unknown tool: ticket_service."));
    }
}
