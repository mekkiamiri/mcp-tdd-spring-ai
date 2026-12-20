package club.e2e;

import org.springframework.ai.chat.metadata.Usage;
import org.springframework.ai.chat.model.ChatModel;
import org.springframework.ai.chat.model.ChatResponse;
import org.springframework.ai.chat.prompt.ChatOptions;
import org.springframework.ai.chat.prompt.Prompt;

final class MeteredChatModel implements ChatModel {

    private final ChatModel delegate;
    private long inputTokens;
    private long outputTokens;
    private String lastModel = "";

    MeteredChatModel(ChatModel delegate) {
        this.delegate = delegate;
    }

    @Override
    public ChatResponse call(Prompt prompt) {
        ChatResponse response = delegate.call(prompt);
        Usage usage = response.getMetadata().getUsage();
        inputTokens += usage.getPromptTokens() == null ? 0 : usage.getPromptTokens();
        outputTokens += usage.getCompletionTokens() == null ? 0 : usage.getCompletionTokens();
        lastModel = response.getMetadata().getModel() == null ? "" : response.getMetadata().getModel();
        return response;
    }

    @Override
    public ChatOptions getDefaultOptions() {
        return delegate.getDefaultOptions();
    }

    long inputTokens() {
        return inputTokens;
    }

    long outputTokens() {
        return outputTokens;
    }

    String lastModel() {
        return lastModel;
    }
}
