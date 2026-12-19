package io.github.mekkiamiri.toolchoice.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Test;

class CassetteTest {

    static final String REQUEST = "I want to return my ticket B-2026-0042, I'm sick.";
    static final CatalogFingerprint V1 = new CatalogFingerprint("1".repeat(64));
    static final CatalogFingerprint V3 = new CatalogFingerprint("3".repeat(64));
    static final Choice GOOD = Choice.tool("refund_ticket", Map.of("ticket_number", "B-2026-0042"));
    static final Choice REFUSAL = Choice.none("No.");
    static final Recording FIVE = new Recording(V1, "claude-haiku-5-5", LocalDate.of(2026, 12, 14),
            List.of(GOOD, GOOD, GOOD, GOOD, REFUSAL));

    @Test
    void the_cassette_returns_the_choices_recorded_on_the_same_catalog() {
        Cassette cassette = Cassette.empty().with(REQUEST, FIVE);
        assertThat(cassette.choicesFor(REQUEST, V1, 5)).containsExactly(GOOD, GOOD, GOOD, GOOD, REFUSAL);
        assertThat(cassette.choicesFor(REQUEST, V1, 2)).containsExactly(GOOD, GOOD);
        assertThat(cassette.stale(REQUEST, V1)).isFalse();
    }

    @Test
    void a_changed_catalog_makes_the_cassette_stale() {
        Cassette cassette = Cassette.empty().with(REQUEST, FIVE);
        assertThat(cassette.stale(REQUEST, V3)).isTrue();
        assertThatThrownBy(() -> cassette.choicesFor(REQUEST, V3, 5)).isInstanceOf(CassetteRejected.class)
                .hasMessage("stale cassette for \"" + REQUEST + "\": the tool descriptions changed since "
                        + "the recording (recorded fingerprint 111111111111, current catalog 333333333333). "
                        + "Run again in live mode (-Dtoolchoice.mode=live), read the choices, then record "
                        + "(-Dtoolchoice.mode=record).");
    }

    @Test
    void a_missing_request_is_refused() {
        assertThat(Cassette.empty().stale(REQUEST, V1)).isTrue();
        assertThatThrownBy(() -> Cassette.empty().choicesFor(REQUEST, V1, 5)).isInstanceOf(CassetteRejected.class)
                .hasMessage("no choice recorded for \"" + REQUEST + "\": run with -Dtoolchoice.mode=record");
    }

    @Test
    void too_few_recorded_choices_are_refused() {
        Cassette cassette = Cassette.empty().with(REQUEST, FIVE);
        assertThatThrownBy(() -> cassette.choicesFor(REQUEST, V1, 6)).isInstanceOf(CassetteRejected.class)
                .hasMessage("the cassette holds 5 choices for \"" + REQUEST + "\", the test asks for 6: "
                        + "run with -Dtoolchoice.mode=record");
    }

    @Test
    void adding_a_request_does_not_modify_the_original_cassette_and_replaces_the_previous_one() {
        Cassette empty = Cassette.empty();
        Cassette one = empty.with(REQUEST, FIVE);
        Recording fresh = new Recording(V3, "m", LocalDate.of(2026, 12, 15), List.of(REFUSAL));
        Cassette replaced = one.with(REQUEST, fresh);
        assertThat(empty.requests()).isEmpty();
        assertThat(one.requests()).containsEntry(REQUEST, FIVE);
        assertThat(replaced.requests()).containsExactly(Map.entry(REQUEST, fresh));
    }

    @Test
    void the_requests_are_sorted() {
        Cassette cassette = Cassette.empty().with("b", FIVE).with("a", FIVE);
        assertThat(cassette.requests().keySet()).containsExactly("a", "b");
    }

    @Test
    void the_recording_copies_its_choices() {
        List<Choice> choices = new java.util.ArrayList<>(List.of(GOOD));
        Recording recording = new Recording(V1, "m", LocalDate.of(2026, 12, 14), choices);
        choices.add(REFUSAL);
        assertThat(recording.choices()).containsExactly(GOOD);
    }
}
