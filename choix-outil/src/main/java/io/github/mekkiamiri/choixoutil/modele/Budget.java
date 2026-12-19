package io.github.mekkiamiri.choixoutil.modele;

import java.util.Locale;

public final class Budget {

    private final double plafond;
    private double depense;

    public Budget(double plafond) {
        if (plafond <= 0) {
            throw new IllegalArgumentException("budget impossible : " + plafond);
        }
        this.plafond = plafond;
    }

    public double plafond() {
        return plafond;
    }

    public synchronized double depense() {
        return depense;
    }

    synchronized double reserver() {
        if (depense >= plafond) {
            throw new IllegalStateException(String.format(Locale.ROOT,
                    "budget du mode réel atteint : %.4f $ dépensés sur %.4f $ (choix.budget)", depense, plafond));
        }
        return plafond - depense;
    }

    synchronized void ajouter(double cout) {
        depense += cout;
    }
}
