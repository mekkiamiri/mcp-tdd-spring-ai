package io.github.mekkiamiri.choixoutil.modele;

import org.springframework.ai.anthropic.AnthropicChatModel;
import org.springframework.ai.anthropic.AnthropicChatOptions;
import org.springframework.ai.chat.model.ChatModel;

public final class FabriqueAnthropic extends FabriqueSpringAi {

    @Override
    protected ChatModel chatModel(ContexteModele contexte) {
        return AnthropicChatModel.builder()
                .options(AnthropicChatOptions.builder().model(contexte.nomModele()).maxTokens(1024).build()).build();
    }

    @Override
    protected Tarif tarif(ContexteModele contexte) {
        String tarif = System.getProperty("choix.tarif", "");
        return tarif.isBlank() ? Tarif.pour(contexte.nomModele()) : Tarif.depuis(tarif);
    }
}
