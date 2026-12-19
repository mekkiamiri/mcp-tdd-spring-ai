package tests.r8;

import io.github.mekkiamiri.choixoutil.modele.ContexteModele;
import io.github.mekkiamiri.choixoutil.modele.FabriqueModele;
import io.github.mekkiamiri.choixoutil.modele.Modele;

public final class MoteurInterdit implements FabriqueModele {

    @Override
    public Modele creer(ContexteModele contexte) {
        throw new IllegalStateException("le rejeu a voulu appeler le modèle");
    }
}
