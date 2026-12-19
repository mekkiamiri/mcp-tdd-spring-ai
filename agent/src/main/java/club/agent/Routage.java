package club.agent;

public final class Routage {

    public static final String OUTILS = "outils";
    public static final String FIN = "fin";

    private Routage() {
    }

    public static String apresModele(EtatAgent etat) {
        return etat.aExecuter().isEmpty() ? FIN : OUTILS;
    }
}
