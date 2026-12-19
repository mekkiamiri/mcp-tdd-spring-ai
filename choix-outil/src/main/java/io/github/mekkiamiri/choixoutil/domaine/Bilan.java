package io.github.mekkiamiri.choixoutil.domaine;

import java.util.List;

public record Bilan(String demande, Exigence exigence, Seuil seuil, List<Choix> choix) {

    public Bilan {
        choix = List.copyOf(choix);
    }

    public static Bilan de(String demande, Exigence exigence, Seuil seuil, List<Choix> choix) {
        if (choix.size() != seuil.rejeux()) {
            throw new IllegalArgumentException(seuil.rejeux() + " rejeux demandés, " + choix.size() + " choix obtenus");
        }
        return new Bilan(demande, exigence, seuil, choix);
    }

    public long conformes() {
        return choix.stream().filter(exigence::respectee).count();
    }

    public boolean tenu() {
        return seuil.tenu(conformes());
    }

    public String resume() {
        return exigence + " : " + conformes() + " sur " + choix.size() + " (" + seuil + ")";
    }

    public String message() {
        StringBuilder texte = new StringBuilder("choix d'outil insuffisant pour « ").append(demande).append(" »\n")
                .append("attendu : ").append(exigence).append(", ").append(seuil).append('\n')
                .append("obtenu  : ").append(conformes()).append(" sur ").append(choix.size());
        for (int i = 0; i < choix.size(); i++) {
            texte.append("\n  ").append(i + 1).append(". ").append(choix.get(i));
        }
        return texte.toString();
    }
}
