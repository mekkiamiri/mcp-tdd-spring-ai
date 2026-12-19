package io.github.mekkiamiri.toolchoice.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;

import java.util.List;

import org.junit.jupiter.api.Test;

class CatalogFingerprintTest {

    static final String SCHEMA = "{\"properties\":{\"ticket_number\":{\"type\":\"string\"}},\"type\":\"object\"}";
    static final DescribedTool SEARCH = new DescribedTool("search_match", "Searches the upcoming matches.", "{}");
    static final DescribedTool REFUND_V1 = new DescribedTool("refund_ticket",
            "Refunds a purchased ticket. Use when the fan can no longer come to the match.", SCHEMA);
    static final DescribedTool REFUND_V3 = new DescribedTool("refund_ticket",
            "Refunds a purchased ticket. Reserved for matches cancelled by the club.", SCHEMA);

    @Test
    void the_order_of_the_tools_does_not_change_the_fingerprint() {
        assertThat(CatalogFingerprint.of(List.of(SEARCH, REFUND_V1)))
                .isEqualTo(CatalogFingerprint.of(List.of(REFUND_V1, SEARCH)));
    }

    @Test
    void a_changed_description_changes_the_fingerprint() {
        assertThat(CatalogFingerprint.of(List.of(SEARCH, REFUND_V1)))
                .isNotEqualTo(CatalogFingerprint.of(List.of(SEARCH, REFUND_V3)));
    }

    @Test
    void a_changed_schema_changes_the_fingerprint() {
        DescribedTool otherSchema = new DescribedTool(REFUND_V1.name(), REFUND_V1.description(), "{}");
        assertThat(CatalogFingerprint.of(List.of(REFUND_V1))).isNotEqualTo(CatalogFingerprint.of(List.of(otherSchema)));
    }

    @Test
    void a_changed_name_changes_the_fingerprint() {
        DescribedTool renamed = new DescribedTool("return_ticket", REFUND_V1.description(), SCHEMA);
        assertThat(CatalogFingerprint.of(List.of(REFUND_V1))).isNotEqualTo(CatalogFingerprint.of(List.of(renamed)));
    }

    @Test
    void the_fields_do_not_mix() {
        DescribedTool a = new DescribedTool("ab", "c", "{}");
        DescribedTool b = new DescribedTool("a", "bc", "{}");
        assertThat(CatalogFingerprint.of(List.of(a))).isNotEqualTo(CatalogFingerprint.of(List.of(b)));
    }

    @Test
    void the_fingerprint_is_a_known_sha256() {
        assertThat(CatalogFingerprint.of(List.of()).value())
                .isEqualTo("e3b0c44298fc1c149afbf4c8996fb92427ae41e4649b934ca495991b7852b855");
        assertThat(CatalogFingerprint.of(List.of(SEARCH)).value()).hasSize(64).matches("[0-9a-f]{64}");
    }

    @Test
    void the_abbreviated_form_keeps_12_characters() {
        assertThat(CatalogFingerprint.of(List.of()).abbreviated()).isEqualTo("e3b0c44298fc");
        assertThat(CatalogFingerprint.of(List.of())).hasToString("e3b0c44298fc");
    }

    @Test
    void a_value_that_is_not_a_sha256_is_refused() {
        assertThatIllegalArgumentException().isThrownBy(() -> new CatalogFingerprint("abc"))
                .withMessage("invalid fingerprint: abc");
        assertThatIllegalArgumentException().isThrownBy(() -> new CatalogFingerprint(null));
        assertThat(new CatalogFingerprint("A".repeat(64)).value()).isEqualTo("a".repeat(64));
    }
}
