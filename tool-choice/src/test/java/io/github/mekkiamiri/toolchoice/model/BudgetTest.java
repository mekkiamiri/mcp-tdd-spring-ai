package io.github.mekkiamiri.toolchoice.model;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalStateException;

import org.junit.jupiter.api.Test;

class BudgetTest {

    @Test
    void a_budget_spent_exactly_refuses_the_next_call() {
        Budget budget = new Budget(0.5);
        budget.add(0.5);

        assertThatIllegalStateException().isThrownBy(budget::reserve).withMessageContaining("live mode budget reached");
    }

    @Test
    void a_started_budget_reserves_what_remains() {
        Budget budget = new Budget(0.5);
        budget.add(0.125);

        assertThat(budget.reserve()).isEqualTo(0.375);
    }
}
