package io.github.mekkiamiri.choixoutil.domaine;

import java.util.Collections;
import java.util.List;
import java.util.SortedMap;
import java.util.TreeMap;

public record Cassette(SortedMap<String, Enregistrement> demandes) {

    private static final String ENREGISTRER = "lancez -Dchoix.mode=enregistrement";

    public Cassette {
        demandes = Collections.unmodifiableSortedMap(new TreeMap<>(demandes));
    }

    public static Cassette vide() {
        return new Cassette(new TreeMap<>());
    }

    public Cassette avec(String demande, Enregistrement enregistrement) {
        TreeMap<String, Enregistrement> suite = new TreeMap<>(demandes);
        suite.put(demande, enregistrement);
        return new Cassette(suite);
    }

    public boolean perimee(String demande, EmpreinteCatalogue actuelle) {
        Enregistrement enregistrement = demandes.get(demande);
        return enregistrement == null || !enregistrement.empreinte().equals(actuelle);
    }

    public List<Choix> choixPour(String demande, EmpreinteCatalogue actuelle, int rejeux) {
        Enregistrement enregistrement = demandes.get(demande);
        if (enregistrement == null) {
            throw new CassetteRefusee("aucun choix enregistré pour « " + demande + " » : " + ENREGISTRER);
        }
        if (!enregistrement.empreinte().equals(actuelle)) {
            throw new CassetteRefusee("cassette périmée pour « " + demande + " » : la description des outils a changé "
                    + "depuis l'enregistrement (empreinte enregistrée " + enregistrement.empreinte().abregee()
                    + ", catalogue actuel " + actuelle.abregee() + "). Relancez en mode reel (-Dchoix.mode=reel), "
                    + "relisez les choix, puis enregistrez (-Dchoix.mode=enregistrement).");
        }
        if (enregistrement.choix().size() < rejeux) {
            throw new CassetteRefusee("la cassette contient " + enregistrement.choix().size() + " choix pour « "
                    + demande + " », le test en demande " + rejeux + " : " + ENREGISTRER);
        }
        return enregistrement.choix().subList(0, rejeux);
    }

}
