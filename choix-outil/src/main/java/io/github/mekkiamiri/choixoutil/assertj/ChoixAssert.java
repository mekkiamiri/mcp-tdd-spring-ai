package io.github.mekkiamiri.choixoutil.assertj;

import org.assertj.core.api.AbstractAssert;

import io.github.mekkiamiri.choixoutil.domaine.Bilan;
import io.github.mekkiamiri.choixoutil.domaine.Exigence;
import io.github.mekkiamiri.choixoutil.domaine.Seuil;
import io.github.mekkiamiri.choixoutil.junit.Demande;

public final class ChoixAssert extends AbstractAssert<ChoixAssert, Demande> {

    private Exigence exigence;

    ChoixAssert(Demande demande) {
        super(demande, ChoixAssert.class);
    }

    public ChoixAssert appelle(String outil) {
        exigence = Exigence.appel(outil);
        return this;
    }

    public ChoixAssert avecArgument(String nom, Object valeur) {
        exigence = exigenceDeclaree("avecArgument").avecArgument(nom, valeur);
        return this;
    }

    public Proportion auMoins(int attendus) {
        return new Proportion(exigenceDeclaree("auMoins"), attendus);
    }

    private Exigence exigenceDeclaree(String etape) {
        if (exigence == null) {
            throw new IllegalStateException("appelle(outil) d'abord, puis " + etape);
        }
        return exigence;
    }

    public final class Proportion {

        private final Exigence exigenceFigee;
        private final int attendus;

        private Proportion(Exigence exigenceFigee, int attendus) {
            this.exigenceFigee = exigenceFigee;
            this.attendus = attendus;
        }

        public Bilan sur(int rejeux) {
            Seuil seuil = new Seuil(attendus, rejeux);
            Bilan bilan = Bilan.de(actual.texte(), exigenceFigee, seuil, actual.jouer(rejeux));
            actual.noter(bilan);
            if (!bilan.tenu()) {
                failWithMessage("%s", bilan.message() + "\n" + actual.contexte());
            }
            return bilan;
        }
    }
}
