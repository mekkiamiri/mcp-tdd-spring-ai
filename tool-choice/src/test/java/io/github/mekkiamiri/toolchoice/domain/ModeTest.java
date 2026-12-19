package io.github.mekkiamiri.toolchoice.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;

import org.junit.jupiter.api.Test;

class ModeTest {

    @Test
    void without_a_value_the_mode_is_replay() {
        assertThat(Mode.from(null)).isEqualTo(Mode.REPLAY);
        assertThat(Mode.from(" ")).isEqualTo(Mode.REPLAY);
    }

    @Test
    void the_three_modes_are_read_case_insensitively() {
        assertThat(Mode.from("replay")).isEqualTo(Mode.REPLAY);
        assertThat(Mode.from("LIVE")).isEqualTo(Mode.LIVE);
        assertThat(Mode.from(" record ")).isEqualTo(Mode.RECORD);
    }

    @Test
    void an_unknown_mode_is_refused() {
        assertThatIllegalArgumentException().isThrownBy(() -> Mode.from("real"))
                .withMessage("unknown mode: real (replay, live or record)");
    }

    @Test
    void only_live_and_record_call_the_model() {
        assertThat(Mode.REPLAY.callsTheModel()).isFalse();
        assertThat(Mode.LIVE.callsTheModel()).isTrue();
        assertThat(Mode.RECORD.callsTheModel()).isTrue();
        assertThat(Mode.LIVE).hasToString("live");
    }
}
