package tests.r1;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

import example.club.domain.TicketOffice;
import example.club.domain.ToolReply;

class TicketOfficeTest {

    static final String TICKET = "B-2026-0042";

    @Test
    void refunding_a_purchased_ticket_refunds_it_only_once() {
        TicketOffice office = new TicketOffice();
        office.buy(TICKET);

        ToolReply first = office.refund(TICKET);
        ToolReply second = office.refund(TICKET);

        assertThat(first).isEqualTo(new ToolReply(false, "Ticket B-2026-0042 refunded."));
        assertThat(second).isEqualTo(new ToolReply(true, "Ticket B-2026-0042 already refunded."));
    }

    @Test
    void refunding_an_unknown_ticket_is_an_error() {
        assertThat(new TicketOffice().refund("B-0")).isEqualTo(new ToolReply(true,
                "Ticket B-0 unknown: check the number with the fan. No refund made."));
    }

    @Test
    void exchanging_a_purchased_ticket_moves_it_to_the_target_match() {
        TicketOffice office = new TicketOffice();
        office.buy(TICKET);

        assertThat(office.exchange(TICKET, "M-07"))
                .isEqualTo(new ToolReply(false, "Ticket B-2026-0042 exchanged for a seat at M-07."));
        assertThat(office.refund(TICKET)).isEqualTo(new ToolReply(true, "Ticket B-2026-0042 already exchanged."));
    }

    @Test
    void exchanging_an_unknown_ticket_is_an_error() {
        assertThat(new TicketOffice().exchange("B-0", "M-07")).isEqualTo(new ToolReply(true,
                "Ticket B-0 unknown: check the number with the fan. No exchange made."));
    }

    @Test
    void buying_a_ticket_again_puts_it_back_in_the_purchased_state() {
        TicketOffice office = new TicketOffice();
        office.buy(TICKET);
        office.refund(TICKET);

        office.buy(TICKET);

        assertThat(office.refund(TICKET).error()).isFalse();
    }

    @Test
    void search_match_lists_the_matches_of_the_competition() {
        TicketOffice office = new TicketOffice();

        assertThat(office.search("league"))
                .isEqualTo(new ToolReply(false, "M-07 Saturday 6 pm, 1,200 seats; M-09 Sunday 4 pm, 340 seats."));
        assertThat(office.search("cup")).isEqualTo(new ToolReply(false, "No home match in cup."));
    }
}
