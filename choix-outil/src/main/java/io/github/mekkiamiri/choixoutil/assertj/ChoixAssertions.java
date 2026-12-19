package io.github.mekkiamiri.choixoutil.assertj;

import io.github.mekkiamiri.choixoutil.junit.Demande;

public final class ChoixAssertions {

    private ChoixAssertions() {
    }

    public static ChoixAssert assertThat(Demande demande) {
        return new ChoixAssert(demande);
    }
}
