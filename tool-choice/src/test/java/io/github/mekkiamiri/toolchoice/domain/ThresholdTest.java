package io.github.mekkiamiri.toolchoice.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class ThresholdTest {

    @ParameterizedTest(name = "{0} out of {1}")
    @CsvSource({ "1,0", "0,5", "-1,5", "6,5" })
    void an_impossible_threshold_is_refused(int expected, int attempts) {
        assertThatIllegalArgumentException().isThrownBy(() -> new Threshold(expected, attempts))
                .withMessage("impossible threshold: " + expected + " out of " + attempts);
    }

    @Test
    void the_bounds_are_accepted() {
        assertThat(new Threshold(1, 1).attempts()).isEqualTo(1);
        assertThat(new Threshold(5, 5).expected()).isEqualTo(5);
    }

    @Test
    void the_threshold_is_met_from_the_expected_count() {
        Threshold threshold = new Threshold(4, 5);
        assertThat(threshold.metBy(3)).isFalse();
        assertThat(threshold.metBy(4)).isTrue();
        assertThat(threshold.metBy(5)).isTrue();
    }

    @Test
    void the_threshold_reads_in_english() {
        assertThat(new Threshold(4, 5)).hasToString("at least 4 out of 5");
    }
}
