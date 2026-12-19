package io.github.mekkiamiri.toolchoice.domain;

public record Threshold(int expected, int attempts) {

    public Threshold {
        if (attempts < 1 || expected < 1 || expected > attempts) {
            throw new IllegalArgumentException("impossible threshold: " + expected + " out of " + attempts);
        }
    }

    public boolean metBy(long compliant) {
        return compliant >= expected;
    }

    @Override
    public String toString() {
        return "at least " + expected + " out of " + attempts;
    }
}
