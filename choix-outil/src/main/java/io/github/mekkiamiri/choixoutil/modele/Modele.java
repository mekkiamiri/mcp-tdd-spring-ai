package io.github.mekkiamiri.choixoutil.modele;

import io.github.mekkiamiri.choixoutil.domaine.Choix;

public interface Modele {

    Choix choisir(String demande);

    String nom();

    default double depense() {
        return 0;
    }
}
