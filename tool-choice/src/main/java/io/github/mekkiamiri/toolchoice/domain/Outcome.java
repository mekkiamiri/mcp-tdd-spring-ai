package io.github.mekkiamiri.toolchoice.domain;

import java.util.List;

public record Outcome(String request, Expectation expectation, Threshold threshold, List<Choice> choices) {

    public Outcome {
        choices = List.copyOf(choices);
    }

    public static Outcome of(String request, Expectation expectation, Threshold threshold, List<Choice> choices) {
        if (choices.size() != threshold.attempts()) {
            throw new IllegalArgumentException(threshold.attempts() + " attempts requested, " + choices.size() + " choices obtained");
        }
        return new Outcome(request, expectation, threshold, choices);
    }

    public long compliant() {
        return choices.stream().filter(expectation::metBy).count();
    }

    public boolean met() {
        return threshold.metBy(compliant());
    }

    public String summary() {
        return expectation + ": " + compliant() + " out of " + choices.size() + " (" + threshold + ")";
    }

    public String message() {
        StringBuilder text = new StringBuilder("insufficient tool choice for \"").append(request).append("\"\n")
                .append("expected: ").append(expectation).append(", ").append(threshold).append('\n')
                .append("obtained: ").append(compliant()).append(" out of ").append(choices.size());
        for (int i = 0; i < choices.size(); i++) {
            text.append("\n  ").append(i + 1).append(". ").append(choices.get(i));
        }
        return text.toString();
    }
}
