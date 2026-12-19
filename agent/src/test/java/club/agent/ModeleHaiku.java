package club.agent;

import org.springframework.ai.anthropic.AnthropicChatModel;
import org.springframework.ai.anthropic.AnthropicChatOptions;

final class ModeleHaiku {

    static final String MODELE = "claude-haiku-5-5";
    static final double PRIX_ENTREE = 0.10 / 1_000_000;
    static final double PRIX_SORTIE = 0.50 / 1_000_000;

    private ModeleHaiku() {
    }

    static AnthropicChatModel creer(String baseUrl, String cle) {
        AnthropicChatOptions.Builder options = AnthropicChatOptions.builder().model(MODELE).maxTokens(2048);
        if (baseUrl != null) {
            options.baseUrl(baseUrl);
        }
        if (cle != null) {
            options.apiKey(cle);
        }
        return AnthropicChatModel.builder().options(options.build()).build();
    }

    static double cout(long entree, long sortie) {
        return entree * PRIX_ENTREE + sortie * PRIX_SORTIE;
    }
}
