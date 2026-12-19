package io.github.mekkiamiri.toolchoice.junit;

import java.util.List;
import java.util.function.Consumer;
import java.util.function.IntFunction;
import java.util.function.Supplier;

import io.github.mekkiamiri.toolchoice.domain.Choice;
import io.github.mekkiamiri.toolchoice.domain.Outcome;

public final class Request {

    private final String text;
    private final IntFunction<List<Choice>> game;
    private final Supplier<String> context;
    private final Consumer<Outcome> tracking;

    public Request(String text, IntFunction<List<Choice>> game, Supplier<String> context) {
        this(text, game, context, outcome -> {
        });
    }

    public Request(String text, IntFunction<List<Choice>> game, Supplier<String> context, Consumer<Outcome> tracking) {
        this.text = text;
        this.game = game;
        this.context = context;
        this.tracking = tracking;
    }

    public void record(Outcome outcome) {
        tracking.accept(outcome);
    }

    public String text() {
        return text;
    }

    public List<Choice> play(int attempts) {
        return game.apply(attempts);
    }

    public String context() {
        return context.get();
    }

    @Override
    public String toString() {
        return "\"" + text + "\"";
    }
}
