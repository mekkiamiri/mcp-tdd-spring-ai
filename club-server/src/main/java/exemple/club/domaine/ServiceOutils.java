package exemple.club.domaine;

import java.util.List;
import java.util.Map;
import java.util.Optional;

public class ServiceOutils {

    private final VersionCatalogue version;
    private final Billetterie billetterie;
    private final StyleErreurs style;

    public ServiceOutils(VersionCatalogue version, Billetterie billetterie) {
        this(version, billetterie, StyleErreurs.EXPLICITES);
    }

    public ServiceOutils(VersionCatalogue version, Billetterie billetterie, StyleErreurs style) {
        this.version = version;
        this.billetterie = billetterie;
        this.style = style;
    }

    public Reponse appeler(String nomOutil, Map<String, ?> arguments) {
        return style.appliquer(executer(nomOutil, arguments));
    }

    private Reponse executer(String nomOutil, Map<String, ?> arguments) {
        Optional<DefinitionOutil> definition = CatalogueBilletterie.pour(version).stream()
                .filter(d -> d.nom().equals(nomOutil)).findFirst();
        if (definition.isEmpty()) {
            return Reponse.erreur("Outil inconnu : " + nomOutil + ".");
        }
        List<ChampOutil> champs = definition.get().champs();
        for (ChampOutil champ : champs) {
            if (champ.requis() && arguments.get(champ.nom()) == null) {
                return Reponse.erreur("Champ requis manquant : " + champ.nom() + ".");
            }
        }
        return switch (nomOutil) {
            case "chercher_match" -> billetterie.chercher(valeur(arguments, champs.get(0)));
            case "rembourser_billet" -> billetterie.rembourser(valeur(arguments, champs.get(0)));
            case "echanger_billet" -> billetterie.echanger(valeur(arguments, champs.get(0)), valeur(arguments, champs.get(1)));
            case "service_billet" -> Reponse.ok("Demande enregistrée pour le billet " + valeur(arguments, champs.get(0))
                    + " ; un conseiller vous recontacte sous 48 h.");
            case "transferer_billet" -> Reponse.ok("Billet " + valeur(arguments, champs.get(0)) + " transféré à "
                    + valeur(arguments, champs.get(1)) + " ; le nouveau billet lui est envoyé.");
            default -> Reponse.ok("Ouverture des portes 2 h avant le coup d'envoi.");
        };
    }

    private static String valeur(Map<String, ?> arguments, ChampOutil champ) {
        return String.valueOf(arguments.get(champ.nom()));
    }
}
