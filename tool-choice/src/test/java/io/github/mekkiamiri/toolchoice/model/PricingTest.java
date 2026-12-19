package io.github.mekkiamiri.toolchoice.model;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;
import static org.assertj.core.api.Assertions.within;

import org.junit.jupiter.api.Test;

class PricingTest {

    @Test
    void a_haiku_call_of_828_input_tokens_and_134_output_tokens_costs_0_00015_dollar() {
        assertThat(Pricing.HAIKU.cost(828, 134)).isCloseTo(0.0001498, within(1e-9));
    }

    @Test
    void the_pricing_is_deduced_from_the_model_name() {
        assertThat(Pricing.forModel("claude-haiku-5-5")).isEqualTo(Pricing.HAIKU);
        assertThat(Pricing.forModel("CLAUDE-HAIKU")).isEqualTo(Pricing.HAIKU);
        assertThat(Pricing.forModel("small-model")).isEqualTo(Pricing.FREE);
    }

    @Test
    void a_pricing_is_written_input_slash_output() {
        assertThat(Pricing.from(" 3 / 15 ")).isEqualTo(new Pricing(3, 15));
    }

    @Test
    void a_badly_written_pricing_is_refused() {
        assertThatIllegalArgumentException().isThrownBy(() -> Pricing.from("3"))
                .withMessageStartingWith("pricing expected as input/output");
        assertThatIllegalArgumentException().isThrownBy(() -> Pricing.from("1/2/3"));
    }

    @Test
    void a_negative_pricing_is_refused() {
        assertThatIllegalArgumentException().isThrownBy(() -> new Pricing(-1, 0));
        assertThatIllegalArgumentException().isThrownBy(() -> new Pricing(0, -1));
        assertThat(new Pricing(0, 0)).isEqualTo(Pricing.FREE);
    }

    @Test
    void the_anthropic_factory_reads_the_pricing_from_the_parameter_or_the_model() {
        ModelContext haiku = new ModelContext(null, "", "claude-haiku-5-5", 0.5);
        assertThat(new AnthropicFactory().pricing(haiku)).isEqualTo(Pricing.HAIKU);
        System.setProperty("toolchoice.pricing", "3/15");
        try {
            assertThat(new AnthropicFactory().pricing(haiku)).isEqualTo(new Pricing(3, 15));
        } finally {
            System.clearProperty("toolchoice.pricing");
        }
    }
}
