package io.github.mekkiamiri.choixoutil.domaine;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.stream.Collectors;

public record Choix(String outil, Map<String, Object> arguments, String reponse) {

    private static final int LONGUEUR_CITATION = 160;

    public Choix {
        arguments = arguments == null ? Map.of() : Collections.unmodifiableMap(new LinkedHashMap<>(arguments));
        reponse = reponse == null ? "" : reponse;
    }

    public static Choix outil(String outil, Map<String, Object> arguments) {
        return new Choix(outil, arguments, "");
    }

    public static Choix aucun(String reponse) {
        return new Choix(null, Map.of(), reponse);
    }

    public boolean sansOutil() {
        return outil == null;
    }

    @Override
    public String toString() {
        if (sansOutil()) {
            String texte = reponse.replace('\n', ' ');
            String citation = texte.length() > LONGUEUR_CITATION ? texte.substring(0, LONGUEUR_CITATION) + "…" : texte;
            return "aucun outil : « " + citation + " »";
        }
        return appel(outil, arguments);
    }

    static String appel(String outil, Map<String, Object> arguments) {
        return outil + arguments.entrySet().stream().map(e -> e.getKey() + "=" + e.getValue())
                .collect(Collectors.joining(", ", "(", ")"));
    }
}
