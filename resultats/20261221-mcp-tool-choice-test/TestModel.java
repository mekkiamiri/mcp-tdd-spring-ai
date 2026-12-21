package example.club;

import org.springframework.ai.anthropic.AnthropicChatModel;
import org.springframework.ai.anthropic.AnthropicChatOptions;
import org.springframework.ai.chat.model.ChatModel;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;

@TestConfiguration(proxyBeanMethods = false)
class TestModel {

    @Bean
    ChatModel chatModel() {
        AnthropicChatOptions.Builder options = AnthropicChatOptions.builder().model("claude-haiku-5-5").maxTokens(1024);
        String key = System.getenv("ANTHROPIC_API_KEY");
        if (key == null || key.isBlank()) {
            key = System.getenv("ANTHROPIC_AUTH_TOKEN");
        }
        options.apiKey(key == null || key.isBlank() ? "replay-only" : key);
        String base = System.getenv("ANTHROPIC_BASE_URL");
        if (base != null && !base.isBlank()) {
            options.baseUrl(base);
        }
        return AnthropicChatModel.builder().options(options.build()).build();
    }
}
