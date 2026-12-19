package exemple.club.domaine;

import java.util.Arrays;

public enum StyleErreurs {
    EXPLICITES, VAGUES;

    public static StyleErreurs depuis(String nom) {
        return Arrays.stream(values()).filter(s -> s.name().equalsIgnoreCase(nom)).findFirst()
                .orElseThrow(() -> new IllegalArgumentException("Style d'erreurs inconnu : " + nom));
    }

    Reponse appliquer(Reponse reponse) {
        return this == VAGUES && reponse.erreur() ? Reponse.erreur("Requête invalide.") : reponse;
    }
}
