package club.agent;

import org.springframework.ai.anthropic.AnthropicChatModel;
import org.springframework.ai.anthropic.AnthropicChatOptions;

final class HaikuModel {

    static final String MODEL = "claude-haiku-5-5";
    static final double INPUT_PRICE = 0.10 / 1_000_000;
    static final double OUTPUT_PRICE = 0.50 / 1_000_000;

    private HaikuModel() {
    }

    static AnthropicChatModel create(String baseUrl, String key) {
        AnthropicChatOptions.Builder options = AnthropicChatOptions.builder().model(MODEL).maxTokens(2048);
        if (baseUrl != null) {
            options.baseUrl(baseUrl);
        }
        if (key != null) {
            options.apiKey(key);
        }
        return AnthropicChatModel.builder().options(options.build()).build();
    }

    static double cost(long input, long output) {
        return input * INPUT_PRICE + output * OUTPUT_PRICE;
    }
}
