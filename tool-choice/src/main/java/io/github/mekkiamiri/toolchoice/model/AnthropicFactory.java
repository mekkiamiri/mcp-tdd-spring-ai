package io.github.mekkiamiri.toolchoice.model;

import org.springframework.ai.anthropic.AnthropicChatModel;
import org.springframework.ai.anthropic.AnthropicChatOptions;
import org.springframework.ai.chat.model.ChatModel;

public final class AnthropicFactory extends SpringAiFactory {

    @Override
    protected ChatModel chatModel(ModelContext context) {
        return AnthropicChatModel.builder()
                .options(AnthropicChatOptions.builder().model(context.modelName()).maxTokens(1024).build()).build();
    }

    @Override
    protected Pricing pricing(ModelContext context) {
        String pricing = System.getProperty("toolchoice.pricing", "");
        return pricing.isBlank() ? Pricing.forModel(context.modelName()) : Pricing.from(pricing);
    }
}
