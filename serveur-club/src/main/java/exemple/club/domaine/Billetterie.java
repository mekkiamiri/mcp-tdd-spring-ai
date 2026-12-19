package exemple.club.domaine;

import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

public class Billetterie {

    enum Etat { ACHETE, REMBOURSE, ECHANGE }

    static final Set<String> CALENDRIER = Set.of("M-07", "M-09");

    private final Map<String, Etat> billets = new ConcurrentHashMap<>();

    public void acheter(String numero) {
        billets.put(numero, Etat.ACHETE);
    }

    Map<String, Etat> instantane() {
        return Map.copyOf(billets);
    }

    Reponse rembourser(String numero) {
        return changer(numero, Etat.REMBOURSE, "Billet " + numero + " remboursé.", "Aucun remboursement effectué.");
    }

    Reponse echanger(String numero, String match) {
        if (!CALENDRIER.contains(match)) {
            return Reponse.erreur("Match " + match + " inconnu : utilisez chercher_match pour obtenir "
                    + "l'identifiant du match (par exemple M-07). Aucun échange effectué.");
        }
        return changer(numero, Etat.ECHANGE, "Billet " + numero + " échangé contre une place pour " + match + ".",
                "Aucun échange effectué.");
    }

    private Reponse changer(String numero, Etat cible, String succes, String sansEffet) {
        Etat[] avant = new Etat[1];
        billets.computeIfPresent(numero, (cle, etat) -> {
            avant[0] = etat;
            return etat == Etat.ACHETE ? cible : etat;
        });
        if (avant[0] == null) {
            return Reponse.erreur("Billet " + numero + " inconnu : vérifiez le numéro auprès du supporter. " + sansEffet);
        }
        if (avant[0] == Etat.REMBOURSE) {
            return Reponse.erreur("Billet " + numero + " déjà remboursé.");
        }
        if (avant[0] == Etat.ECHANGE) {
            return Reponse.erreur("Billet " + numero + " déjà échangé.");
        }
        return Reponse.ok(succes);
    }

    Reponse chercher(String competition) {
        if ("championnat".equalsIgnoreCase(competition)) {
            return Reponse.ok("M-07 samedi 18h, 1 200 places ; M-09 dimanche 16h, 340 places.");
        }
        return Reponse.ok("Aucun match à domicile en " + competition + ".");
    }
}
