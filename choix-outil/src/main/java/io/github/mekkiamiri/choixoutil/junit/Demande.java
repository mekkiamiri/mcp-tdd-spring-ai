package io.github.mekkiamiri.choixoutil.junit;

import java.util.List;
import java.util.function.Consumer;
import java.util.function.IntFunction;
import java.util.function.Supplier;

import io.github.mekkiamiri.choixoutil.domaine.Bilan;
import io.github.mekkiamiri.choixoutil.domaine.Choix;

public final class Demande {

    private final String texte;
    private final IntFunction<List<Choix>> jeu;
    private final Supplier<String> contexte;
    private final Consumer<Bilan> suivi;

    public Demande(String texte, IntFunction<List<Choix>> jeu, Supplier<String> contexte) {
        this(texte, jeu, contexte, bilan -> {
        });
    }

    public Demande(String texte, IntFunction<List<Choix>> jeu, Supplier<String> contexte, Consumer<Bilan> suivi) {
        this.texte = texte;
        this.jeu = jeu;
        this.contexte = contexte;
        this.suivi = suivi;
    }

    public void noter(Bilan bilan) {
        suivi.accept(bilan);
    }

    public String texte() {
        return texte;
    }

    public List<Choix> jouer(int rejeux) {
        return jeu.apply(rejeux);
    }

    public String contexte() {
        return contexte.get();
    }

    @Override
    public String toString() {
        return "« " + texte + " »";
    }
}
