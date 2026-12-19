package tests.r12;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.within;

import org.junit.jupiter.api.Test;
import org.springframework.ai.chat.metadata.DefaultUsage;
import org.springframework.ai.chat.metadata.Usage;

import io.github.mekkiamiri.toolchoice.model.Pricing;

class CostTest {

    static double cost(Usage usage, Pricing pricing) {
        return pricing.cost(usage.getPromptTokens(), usage.getCompletionTokens());
    }

    @Test
    void the_r6_call_measured_on_v1_costs_less_than_two_ten_thousandths_of_a_dollar() {
        Usage measured = new DefaultUsage(828, 134);

        assertThat(cost(measured, Pricing.HAIKU)).isCloseTo(0.00015, within(0.00001));
    }

    @Test
    void a_night_of_choice_tests_stays_under_one_cent_per_request() {
        Usage attempt = new DefaultUsage(828, 134);
        int requests = 11;
        int attempts = 5;

        assertThat(requests * attempts * cost(attempt, Pricing.HAIKU)).isLessThan(0.01);
    }

    @Test
    void the_replay_in_a_pr_costs_nothing() {
        assertThat(cost(new DefaultUsage(0, 0), Pricing.HAIKU)).isZero();
    }
}
