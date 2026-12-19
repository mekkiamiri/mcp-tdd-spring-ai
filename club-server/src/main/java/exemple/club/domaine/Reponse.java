package exemple.club.domaine;

public record Reponse(boolean erreur, String texte) {

    static Reponse ok(String texte) {
        return new Reponse(false, texte);
    }

    static Reponse erreur(String texte) {
        return new Reponse(true, texte);
    }
}
