package tests.r12;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.within;

import org.junit.jupiter.api.Test;
import org.springframework.ai.chat.metadata.DefaultUsage;
import org.springframework.ai.chat.metadata.Usage;

import io.github.mekkiamiri.toolchoice.model.Pricing;

class CoutTest {

    static double cout(Usage usage, Pricing tarif) {
        return tarif.cost(usage.getPromptTokens(), usage.getCompletionTokens());
    }

    @Test
    void l_appel_r6_mesure_sur_v1_coute_moins_de_deux_dix_millemes_de_dollar() {
        Usage mesure = new DefaultUsage(828, 134);

        assertThat(cout(mesure, Pricing.HAIKU)).isCloseTo(0.00015, within(0.00001));
    }

    @Test
    void une_nuit_de_tests_de_choix_reste_sous_le_centime_par_demande() {
        Usage essai = new DefaultUsage(828, 134);
        int demandes = 11;
        int essais = 5;

        assertThat(demandes * essais * cout(essai, Pricing.HAIKU)).isLessThan(0.01);
    }

    @Test
    void le_rejeu_en_pr_ne_coute_rien() {
        assertThat(cout(new DefaultUsage(0, 0), Pricing.HAIKU)).isZero();
    }
}
