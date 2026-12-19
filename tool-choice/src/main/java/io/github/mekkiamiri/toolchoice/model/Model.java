package io.github.mekkiamiri.toolchoice.model;

import io.github.mekkiamiri.toolchoice.domain.Choice;

public interface Model {

    Choice choose(String request);

    String name();

    default double spent() {
        return 0;
    }
}
