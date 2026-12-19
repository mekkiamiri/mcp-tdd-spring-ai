package io.github.mekkiamiri.choixoutil.modele;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

import org.springframework.ai.chat.model.ChatModel;

public abstract class FabriqueSpringAi implements FabriqueModele {

    private static final Map<Double, Budget> BUDGETS = new ConcurrentHashMap<>();

    protected abstract ChatModel chatModel(ContexteModele contexte);

    protected Tarif tarif(ContexteModele contexte) {
        return Tarif.GRATUIT;
    }

    protected Budget budget(ContexteModele contexte) {
        return BUDGETS.computeIfAbsent(contexte.budget(), Budget::new);
    }

    @Override
    public Modele creer(ContexteModele contexte) {
        return new ModeleSpringAi(chatModel(contexte), contexte, tarif(contexte), budget(contexte));
    }
}
