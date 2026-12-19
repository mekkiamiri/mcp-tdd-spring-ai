package io.github.mekkiamiri.toolchoice.assertj;

import io.github.mekkiamiri.toolchoice.junit.Request;

public final class ChoiceAssertions {

    private ChoiceAssertions() {
    }

    public static ChoiceAssert assertThat(Request request) {
        return new ChoiceAssert(request);
    }
}
