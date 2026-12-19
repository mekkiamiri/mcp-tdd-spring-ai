package io.github.mekkiamiri.choixoutil.modele;

import java.util.Locale;

public record Tarif(double entreeParMillion, double sortieParMillion) {

    public static final Tarif GRATUIT = new Tarif(0, 0);
    public static final Tarif HAIKU = new Tarif(0.10, 0.50);

    public Tarif {
        if (entreeParMillion < 0 || sortieParMillion < 0) {
            throw new IllegalArgumentException("tarif impossible : " + entreeParMillion + " / " + sortieParMillion);
        }
    }

    public static Tarif depuis(String texte) {
        String[] prix = texte.strip().split("/");
        if (prix.length != 2) {
            throw new IllegalArgumentException("tarif attendu sous la forme entrée/sortie en $ par million de jetons : "
                    + texte);
        }
        return new Tarif(Double.parseDouble(prix[0].strip()), Double.parseDouble(prix[1].strip()));
    }

    public static Tarif pour(String modele) {
        return modele.toLowerCase(Locale.ROOT).contains("haiku") ? HAIKU : GRATUIT;
    }

    public double cout(long jetonsEntree, long jetonsSortie) {
        return (jetonsEntree * entreeParMillion + jetonsSortie * sortieParMillion) / 1_000_000;
    }
}
