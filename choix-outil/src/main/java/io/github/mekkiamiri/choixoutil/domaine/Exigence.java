package io.github.mekkiamiri.choixoutil.domaine;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;

public record Exigence(String outil, Map<String, Object> arguments) {

    public Exigence {
        if (outil == null || outil.isBlank()) {
            throw new IllegalArgumentException("outil attendu vide");
        }
        arguments = Collections.unmodifiableMap(new LinkedHashMap<>(arguments));
    }

    public static Exigence appel(String outil) {
        return new Exigence(outil, Map.of());
    }

    public Exigence avecArgument(String nom, Object valeur) {
        Map<String, Object> suite = new LinkedHashMap<>(arguments);
        suite.put(nom, valeur);
        return new Exigence(outil, suite);
    }

    public boolean respectee(Choix choix) {
        if (!outil.equals(choix.outil())) {
            return false;
        }
        return arguments.entrySet().stream().allMatch(attendu -> choix.arguments().containsKey(attendu.getKey())
                && String.valueOf(attendu.getValue()).equals(String.valueOf(choix.arguments().get(attendu.getKey()))));
    }

    @Override
    public String toString() {
        return Choix.appel(outil, arguments);
    }
}
