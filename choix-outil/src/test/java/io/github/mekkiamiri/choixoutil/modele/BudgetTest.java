package io.github.mekkiamiri.choixoutil.modele;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalStateException;

import org.junit.jupiter.api.Test;

class BudgetTest {

    @Test
    void un_budget_depense_exactement_refuse_le_prochain_appel() {
        Budget budget = new Budget(0.5);
        budget.ajouter(0.5);

        assertThatIllegalStateException().isThrownBy(budget::reserver).withMessageContaining("budget du mode réel atteint");
    }

    @Test
    void un_budget_entame_reserve_ce_qui_reste() {
        Budget budget = new Budget(0.5);
        budget.ajouter(0.125);

        assertThat(budget.reserver()).isEqualTo(0.375);
    }
}
