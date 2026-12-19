package io.github.mekkiamiri.choixoutil.junit;

import java.lang.reflect.InvocationTargetException;

import io.github.mekkiamiri.choixoutil.modele.FabriqueModele;

final class Moteurs {

    private Moteurs() {
    }

    static FabriqueModele fabrique(Class<? extends FabriqueModele> moteur) {
        try {
            var constructeur = moteur.getDeclaredConstructor();
            constructeur.setAccessible(true);
            return constructeur.newInstance();
        } catch (InstantiationException | IllegalAccessException | NoSuchMethodException e) {
            throw new IllegalStateException("moteur impossible à créer : " + moteur.getName(), e);
        } catch (InvocationTargetException e) {
            throw new IllegalStateException("moteur impossible à créer : " + moteur.getName(), e.getCause());
        }
    }
}
