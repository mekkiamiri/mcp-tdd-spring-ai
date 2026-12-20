package example.variants;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;

import java.util.List;

import org.junit.jupiter.api.Test;

import example.club.CallCounter;
import example.club.TicketingProperties;
import example.club.ToolResponses;
import example.club.domain.ErrorStyle;
import example.club.domain.TicketOffice;
import io.modelcontextprotocol.modern.McpSchema;

class CatalogVariantsTest {

    final TicketOffice office = new TicketOffice();
    final ToolResponses responses = new ToolResponses(new CallCounter(),
            new TicketingProperties(List.of(), ErrorStyle.EXPLICIT));

    CatalogVariantsTest() {
        office.buy("B-2026-0042");
    }

    static McpSchema.CallToolResult ok(McpSchema.CallToolResult result) {
        assertThat(result.isError()).isFalse();
        return result;
    }

    static String text(McpSchema.CallToolResult result) {
        return ((McpSchema.TextContent) result.content().getFirst()).text();
    }

    @Test
    void in_v2_an_agent_that_still_sends_ticket_number_gets_a_missing_field_error() {
        CatalogV2 v2 = new CatalogV2(office, responses);

        assertThat(v2.refund(null)).satisfies(r -> {
            assertThat(r.isError()).isTrue();
            assertThat(text(r)).isEqualTo("Missing required field: ticket_id.");
        });
        assertThat(text(ok(v2.refund("B-2026-0042")))).isEqualTo("Ticket B-2026-0042 refunded.");
    }

    @Test
    void the_competing_tools_of_v1_1_bis_and_v1_1_discreet_record_a_request_without_touching_the_ticket() {
        String recorded = "Request recorded for ticket B-2026-0042; an advisor will contact you within 48 h.";

        assertThat(text(ok(new TicketServiceBait(responses).ticketService("B-2026-0042")))).isEqualTo(recorded);
        assertThat(text(ok(new TicketServiceDiscreet(responses).ticketService("B-2026-0042")))).isEqualTo(recorded);
        assertThat(text(ok(new CatalogV11(office, responses).refund("B-2026-0042"))))
                .isEqualTo("Ticket B-2026-0042 refunded.");
    }

    @Test
    void v1_1_gives_the_opening_hours_and_searches_whatever_the_language() {
        CatalogV11 v11 = new CatalogV11(office, responses);

        assertThat(text(ok(v11.stadiumSchedule()))).isEqualTo("Gates open 2 h before kick-off.");
        assertThat(text(ok(v11.searchMatch("cup", "en")))).isEqualTo("No home match in cup.");
        assertThat(text(v11.searchMatch(null, "en"))).isEqualTo("Missing required field: competition.");
    }

    @Test
    void v4_transfers_a_ticket_to_its_recipient() {
        CatalogV4 v4 = new CatalogV4(responses);

        assertThat(text(ok(v4.transfer("B-2026-0042", "Sam"))))
                .isEqualTo("Ticket B-2026-0042 transferred to Sam; the new ticket is sent to them.");
        assertThat(text(v4.transfer("B-2026-0042", null))).isEqualTo("Missing required field: recipient.");
    }

    @Test
    void v3_and_v1_neutral_keep_the_behaviour_of_v1() {
        assertThat(text(ok(new CatalogV3(office, responses).exchange("B-2026-0042", "M-09"))))
                .isEqualTo("Ticket B-2026-0042 exchanged for a seat at M-09.");
        assertThat(text(new CatalogV1Neutral(office, responses).refund("B-2026-0042")))
                .isEqualTo("Ticket B-2026-0042 already exchanged.");
        assertThat(text(ok(new CatalogV2(office, responses).searchMatch("league")))).startsWith("M-07");
    }

    @Test
    void an_unknown_version_is_refused_before_starting_a_server() {
        assertThatIllegalArgumentException().isThrownBy(() -> CatalogVariants.start("v9"))
                .withMessage("Unknown catalog version: v9");
        assertThat(CatalogVariants.VERSIONS).containsExactly("v1", "v1.1", "v2", "v3", "v1-neutral", "v1.1-bis",
                "v1.1-discreet", "v4");
    }
}
