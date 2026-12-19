package example.club.domain;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.Callable;
import java.util.concurrent.CyclicBarrier;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;

import org.junit.jupiter.api.Test;

class DoubleCallTest {

    static final int TICKETS = 2_000;
    static final int SIMULTANEOUS_CALLS = 4;

    @Test
    void an_agent_that_calls_refund_ticket_again_at_the_same_time_refunds_the_ticket_only_once() throws Exception {
        TicketOffice office = new TicketOffice();
        ToolService tools = new ToolService(CatalogVersion.V1, office);
        List<String> refunded = new ArrayList<>();
        try (ExecutorService executor = Executors.newFixedThreadPool(SIMULTANEOUS_CALLS)) {
            for (int i = 0; i < TICKETS; i++) {
                String number = String.format("B-2026-%04d", i);
                office.buy(number);
                CyclicBarrier start = new CyclicBarrier(SIMULTANEOUS_CALLS);
                Callable<ToolReply> call = () -> {
                    start.await();
                    return tools.call("refund_ticket", Map.of("ticket_number", number));
                };
                List<Future<ToolReply>> replies = new ArrayList<>();
                for (int a = 0; a < SIMULTANEOUS_CALLS; a++) {
                    replies.add(executor.submit(call));
                }
                long successes = 0;
                for (Future<ToolReply> reply : replies) {
                    if (!reply.get().error()) {
                        successes++;
                    }
                }
                if (successes > 1) {
                    refunded.add(number + " refunded " + successes + " times");
                }
            }
        }
        assertThat(refunded).isEmpty();
    }

    @Test
    void calling_again_a_refund_already_done_refunds_nothing_more() {
        TicketOffice office = new TicketOffice();
        office.buy("B-2026-0042");
        ToolService tools = new ToolService(CatalogVersion.V1, office);

        ToolReply first = tools.call("refund_ticket", Map.of("ticket_number", "B-2026-0042"));
        Map<String, TicketOffice.State> after = office.snapshot();
        ToolReply again = tools.call("refund_ticket", Map.of("ticket_number", "B-2026-0042"));

        assertThat(first.error()).isFalse();
        assertThat(again.error()).isTrue();
        assertThat(office.snapshot()).isEqualTo(after);
    }
}
