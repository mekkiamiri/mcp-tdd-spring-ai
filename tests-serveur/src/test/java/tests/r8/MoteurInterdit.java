package tests.r8;

import io.github.mekkiamiri.toolchoice.model.Model;
import io.github.mekkiamiri.toolchoice.model.ModelContext;
import io.github.mekkiamiri.toolchoice.model.ModelFactory;

public final class MoteurInterdit implements ModelFactory {

    @Override
    public Model create(ModelContext contexte) {
        throw new IllegalStateException("le rejeu a voulu appeler le modèle");
    }
}
