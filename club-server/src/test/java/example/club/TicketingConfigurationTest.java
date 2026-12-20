package example.club;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;

import org.junit.jupiter.api.Test;

import example.club.domain.ErrorStyle;
import example.club.domain.TicketOffice;

class TicketingConfigurationTest {

    @Test
    void the_ticket_office_starts_with_the_purchased_tickets_of_the_settings() {
        TicketOffice office = new TicketingConfiguration()
                .ticketOffice(new TicketingProperties(List.of("B-2026-0061", "B-2026-0062"), ErrorStyle.EXPLICIT));

        assertThat(office.refund("B-2026-0062").error()).isFalse();
        assertThat(office.refund("B-2026-0042").error()).isTrue();
    }

    @Test
    void the_call_counter_starts_again_from_zero_after_a_reset() {
        CallCounter counter = new CallCounter();
        counter.count();
        counter.count();

        counter.reset();

        assertThat(counter.toolCalls()).isZero();
    }
}
