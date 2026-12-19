package io.github.mekkiamiri.toolchoice.model;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

import org.springframework.ai.chat.model.ChatModel;

public abstract class SpringAiFactory implements ModelFactory {

    private static final Map<Double, Budget> BUDGETS = new ConcurrentHashMap<>();

    protected abstract ChatModel chatModel(ModelContext context);

    protected Pricing pricing(ModelContext context) {
        return Pricing.FREE;
    }

    protected Budget budget(ModelContext context) {
        return BUDGETS.computeIfAbsent(context.budget(), Budget::new);
    }

    @Override
    public Model create(ModelContext context) {
        return new SpringAiModel(chatModel(context), context, pricing(context), budget(context));
    }
}
