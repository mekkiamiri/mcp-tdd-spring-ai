package io.github.mekkiamiri.choixoutil.domaine;

import java.util.Locale;

public enum Mode {
    REJEU("rejeu", false),
    REEL("reel", true),
    ENREGISTREMENT("enregistrement", true);

    private final String code;
    private final boolean appelleLeModele;

    Mode(String code, boolean appelleLeModele) {
        this.code = code;
        this.appelleLeModele = appelleLeModele;
    }

    public static Mode depuis(String valeur) {
        if (valeur == null || valeur.isBlank()) {
            return REJEU;
        }
        String lu = valeur.strip().toLowerCase(Locale.ROOT).replace('é', 'e');
        for (Mode mode : values()) {
            if (mode.code.equals(lu)) {
                return mode;
            }
        }
        throw new IllegalArgumentException("mode inconnu : " + valeur + " (rejeu, reel ou enregistrement)");
    }

    public boolean appelleLeModele() {
        return appelleLeModele;
    }

    @Override
    public String toString() {
        return code;
    }
}
