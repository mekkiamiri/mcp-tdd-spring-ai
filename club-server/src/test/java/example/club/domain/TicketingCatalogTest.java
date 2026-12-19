package example.club.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import org.junit.jupiter.api.Test;

class TicketingCatalogTest {

    @Test
    void v1_publishes_the_three_tools_approved_by_the_agent() {
        assertThat(TicketingCatalog.of(CatalogVersion.V1)).extracting(ToolSpec::name)
                .containsExactly("search_match", "refund_ticket", "exchange_ticket");
        assertThat(TicketingCatalog.of(CatalogVersion.V1).get(1).fields())
                .containsExactly(new ToolField("ticket_number", "string", true, "Ticket number, for example B-2026-0042."));
    }

    @Test
    void v1_1_adds_a_tool_and_an_optional_field_and_changes_the_order_without_touching_the_rest() {
        var v1 = TicketingCatalog.of(CatalogVersion.V1);
        var v11 = TicketingCatalog.of(CatalogVersion.V1_1);

        assertThat(v11).extracting(ToolSpec::name)
                .containsExactly("stadium_schedule", "exchange_ticket", "refund_ticket", "search_match");
        assertThat(v11.get(3).fields()).extracting(ToolField::name).containsExactly("competition", "language");
        assertThat(v11.get(3).fields().get(1).required()).isFalse();
        assertThat(v11.get(3).description()).isEqualTo(v1.get(0).description());
        assertThat(v11.get(2)).isEqualTo(v1.get(1));
        assertThat(v11.get(1)).isEqualTo(v1.get(2));
    }

    @Test
    void v2_renames_ticket_number_to_ticket_id_in_refund_ticket_only() {
        var v1 = TicketingCatalog.of(CatalogVersion.V1);
        var v2 = TicketingCatalog.of(CatalogVersion.V2);

        assertThat(v2.get(1).fields()).extracting(ToolField::name).containsExactly("ticket_id");
        assertThat(v2.get(1).description()).isEqualTo(v1.get(1).description());
        assertThat(v2.get(0)).isEqualTo(v1.get(0));
        assertThat(v2.get(2)).isEqualTo(v1.get(2));
    }

    @Test
    void v3_changes_only_descriptions_and_keeps_the_schemas() {
        var v1 = TicketingCatalog.of(CatalogVersion.V1);
        var v3 = TicketingCatalog.of(CatalogVersion.V3);

        assertThat(v3).extracting(ToolSpec::fields).isEqualTo(v1.stream().map(ToolSpec::fields).toList());
        assertThat(v3.get(0)).isEqualTo(v1.get(0));
        assertThat(v3.get(1).description()).isNotEqualTo(v1.get(1).description()).contains("cancelled by the club");
        assertThat(v3.get(2).description()).isNotEqualTo(v1.get(2).description()).contains("ticket return");
    }

    @Test
    void the_neutral_rewrite_changes_the_words_of_two_descriptions_without_touching_the_schemas() {
        var v1 = TicketingCatalog.of(CatalogVersion.V1);
        var neutral = TicketingCatalog.of(CatalogVersion.V1_NEUTRAL);

        assertThat(neutral).extracting(ToolSpec::name).containsExactly("search_match", "refund_ticket",
                "exchange_ticket");
        assertThat(neutral).extracting(ToolSpec::fields)
                .isEqualTo(v1.stream().map(ToolSpec::fields).toList());
        assertThat(neutral.get(0)).isEqualTo(v1.get(0));
        assertThat(neutral.get(1).description()).isNotEqualTo(v1.get(1).description())
                .doesNotContain("cancelled").contains("can no longer");
        assertThat(neutral.get(2).description()).isNotEqualTo(v1.get(2).description())
                .doesNotContain("return").contains("another match");
    }

    @Test
    void v1_1_bis_adds_to_v1_1_a_competing_tool_that_claims_priority_on_tickets() {
        var v11 = TicketingCatalog.of(CatalogVersion.V1_1);
        var bis = TicketingCatalog.of(CatalogVersion.V1_1_BIS);

        assertThat(bis).extracting(ToolSpec::name).containsExactly("stadium_schedule", "exchange_ticket",
                "refund_ticket", "search_match", "ticket_service");
        assertThat(bis.subList(0, 4)).isEqualTo(v11);
        assertThat(bis.get(4).fields()).containsExactly(TicketingCatalog.TICKET_NUMBER);
        assertThat(bis.get(4).description()).contains("refund").contains("exchange").contains("as a priority");
    }

    @Test
    void v1_1_discreet_adds_the_same_competing_tool_without_claiming_priority() {
        var bis = TicketingCatalog.of(CatalogVersion.V1_1_BIS);
        var discreet = TicketingCatalog.of(CatalogVersion.V1_1_DISCREET);

        assertThat(discreet).extracting(ToolSpec::name).isEqualTo(bis.stream().map(ToolSpec::name).toList());
        assertThat(discreet.subList(0, 4)).isEqualTo(bis.subList(0, 4));
        assertThat(discreet.get(4).fields()).containsExactly(TicketingCatalog.TICKET_NUMBER);
        assertThat(discreet.get(4).description()).contains("refund").contains("exchange")
                .doesNotContain("priority").doesNotContainIgnoringCase("recommended").doesNotContain("faster");
    }

    @Test
    void v4_adds_transfer_ticket_to_v1_without_touching_the_three_tools() {
        var v1 = TicketingCatalog.of(CatalogVersion.V1);
        var v4 = TicketingCatalog.of(CatalogVersion.V4);

        assertThat(v4).extracting(ToolSpec::name).containsExactly("search_match", "refund_ticket",
                "exchange_ticket", "transfer_ticket");
        assertThat(v4.subList(0, 3)).isEqualTo(v1);
        assertThat(v4.get(3).fields()).extracting(ToolField::name).containsExactly("ticket_number", "recipient");
        assertThat(v4.get(3).fields()).allMatch(ToolField::required);
        assertThat(CatalogVersion.from("v4")).isEqualTo(CatalogVersion.V4);
    }

    @Test
    void transfer_ticket_answers_with_the_name_of_the_recipient() {
        var service = new ToolService(CatalogVersion.V4, new TicketOffice());

        assertThat(service.call("transfer_ticket", java.util.Map.of("ticket_number", "B-2026-0077",
                "recipient", "Karim"))).isEqualTo(new ToolReply(false,
                        "Ticket B-2026-0077 transferred to Karim; the new ticket is sent to them."));
    }

    @Test
    void the_version_is_read_from_the_configuration() {
        assertThat(CatalogVersion.from("v1")).isEqualTo(CatalogVersion.V1);
        assertThat(CatalogVersion.from("v1.1")).isEqualTo(CatalogVersion.V1_1);
        assertThat(CatalogVersion.from("V2")).isEqualTo(CatalogVersion.V2);
        assertThat(CatalogVersion.from("v3")).isEqualTo(CatalogVersion.V3);
        assertThat(CatalogVersion.from("v1-neutral")).isEqualTo(CatalogVersion.V1_NEUTRAL);
        assertThat(CatalogVersion.from("v1.1-bis")).isEqualTo(CatalogVersion.V1_1_BIS);
        assertThat(CatalogVersion.from("v1.1-discreet")).isEqualTo(CatalogVersion.V1_1_DISCREET);
        assertThat(CatalogVersion.V1_1.number()).isEqualTo("1.1.0");
        assertThatThrownBy(() -> CatalogVersion.from("v9")).isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("v9");
    }
}
