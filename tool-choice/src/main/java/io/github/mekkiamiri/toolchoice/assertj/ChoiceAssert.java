package io.github.mekkiamiri.toolchoice.assertj;

import org.assertj.core.api.AbstractAssert;

import io.github.mekkiamiri.toolchoice.domain.Expectation;
import io.github.mekkiamiri.toolchoice.domain.Outcome;
import io.github.mekkiamiri.toolchoice.domain.Threshold;
import io.github.mekkiamiri.toolchoice.junit.Request;

public final class ChoiceAssert extends AbstractAssert<ChoiceAssert, Request> {

    private Expectation expectation;

    ChoiceAssert(Request request) {
        super(request, ChoiceAssert.class);
    }

    public ChoiceAssert calls(String tool) {
        expectation = Expectation.call(tool);
        return this;
    }

    public ChoiceAssert withArgument(String name, Object value) {
        expectation = declaredExpectation("withArgument").withArgument(name, value);
        return this;
    }

    public Proportion atLeast(int expected) {
        return new Proportion(declaredExpectation("atLeast"), expected);
    }

    private Expectation declaredExpectation(String step) {
        if (expectation == null) {
            throw new IllegalStateException("calls(tool) first, then " + step);
        }
        return expectation;
    }

    public final class Proportion {

        private final Expectation frozenExpectation;
        private final int expected;

        private Proportion(Expectation frozenExpectation, int expected) {
            this.frozenExpectation = frozenExpectation;
            this.expected = expected;
        }

        public Outcome outOf(int attempts) {
            Threshold threshold = new Threshold(expected, attempts);
            Outcome outcome = Outcome.of(actual.text(), frozenExpectation, threshold, actual.play(attempts));
            actual.record(outcome);
            if (!outcome.met()) {
                failWithMessage("%s", outcome.message() + "\n" + actual.context());
            }
            return outcome;
        }
    }
}
