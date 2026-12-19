package io.github.mekkiamiri.toolchoice.model;

import java.util.Locale;

public final class Budget {

    private final double cap;
    private double spent;

    public Budget(double cap) {
        if (cap <= 0) {
            throw new IllegalArgumentException("impossible budget: " + cap);
        }
        this.cap = cap;
    }

    public double cap() {
        return cap;
    }

    public synchronized double spent() {
        return spent;
    }

    synchronized double reserve() {
        if (spent >= cap) {
            throw new IllegalStateException(String.format(Locale.ROOT,
                    "live mode budget reached: %.4f $ spent out of %.4f $ (toolchoice.budget)", spent, cap));
        }
        return cap - spent;
    }

    synchronized void add(double cost) {
        spent += cost;
    }
}
