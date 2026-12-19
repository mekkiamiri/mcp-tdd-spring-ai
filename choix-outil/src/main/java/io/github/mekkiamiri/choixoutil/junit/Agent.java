package io.github.mekkiamiri.choixoutil.junit;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import io.github.mekkiamiri.choixoutil.domaine.Bilan;
import io.github.mekkiamiri.choixoutil.domaine.Choix;
import io.github.mekkiamiri.choixoutil.domaine.EmpreinteCatalogue;
import io.github.mekkiamiri.choixoutil.domaine.Enregistrement;
import io.github.mekkiamiri.choixoutil.domaine.Mode;
import io.github.mekkiamiri.choixoutil.mcp.LecteurCatalogue;
import io.github.mekkiamiri.choixoutil.mcp.ServeurTemoin;
import io.github.mekkiamiri.choixoutil.modele.ContexteModele;
import io.github.mekkiamiri.choixoutil.modele.Modele;
import io.github.mekkiamiri.choixoutil.stockage.Journal;
import io.github.mekkiamiri.choixoutil.stockage.MagasinCassettes;
import tools.jackson.databind.JsonNode;

public final class Agent implements AutoCloseable {

    private final Configuration configuration;
    private final String nomCassette;
    private final MagasinCassettes magasin;
    private JsonNode toolsList;
    private EmpreinteCatalogue empreinte;
    private ServeurTemoin temoin;
    private Modele modele;

    Agent(Configuration configuration, String nomCassette) {
        this.configuration = configuration;
        this.nomCassette = nomCassette;
        this.magasin = new MagasinCassettes(configuration.cassettes());
    }

    public Demande demande(String texte) {
        return new Demande(texte, rejeux -> jouer(texte, rejeux), this::contexte, this::noter);
    }

    private List<Choix> jouer(String texte, int rejeux) {
        lireCatalogue();
        if (!configuration.mode().appelleLeModele()) {
            return magasin.lire(nomCassette).choixPour(texte, empreinte, rejeux);
        }
        Modele actif = modele();
        List<Choix> choix = new ArrayList<>();
        for (int i = 0; i < rejeux; i++) {
            choix.add(actif.choisir(texte));
        }
        if (configuration.mode() == Mode.ENREGISTREMENT) {
            magasin.ecrire(nomCassette, magasin.lire(nomCassette).avec(texte,
                    new Enregistrement(empreinte, actif.nom(), LocalDate.now(), choix)));
        }
        return choix;
    }

    private void noter(Bilan bilan) {
        if (!configuration.mode().appelleLeModele()) {
            return;
        }
        Map<String, Object> champs = new LinkedHashMap<>();
        champs.put("mode", configuration.mode().toString());
        champs.put("classe", nomCassette);
        champs.put("demande", bilan.demande());
        champs.put("empreinte", empreinte.valeur());
        champs.put("modele", modele.nom());
        champs.put("attendu", bilan.exigence().toString());
        champs.put("seuil", bilan.seuil().toString());
        champs.put("conformes", bilan.conformes());
        champs.put("temoin_tools_call", temoin.appelsOutil());
        champs.put("depense_cumulee_usd", modele.depense());
        champs.put("choix", bilan.choix());
        configuration.journal().ifPresent(chemin -> new Journal(chemin).ajouter(champs));
    }

    private void lireCatalogue() {
        if (toolsList == null) {
            LecteurCatalogue lecteur = new LecteurCatalogue(configuration.serveur());
            toolsList = lecteur.toolsList();
            empreinte = EmpreinteCatalogue.de(lecteur.outils());
        }
    }

    private Modele modele() {
        if (modele == null) {
            temoin = ServeurTemoin.demarrer(toolsList);
            modele = Moteurs.fabrique(configuration.moteur()).creer(new ContexteModele(temoin.url(),
                    configuration.systeme(), configuration.nomModele(), configuration.budget()));
        }
        return modele;
    }

    private String contexte() {
        if (!configuration.mode().appelleLeModele()) {
            return "mode rejeu, cassette " + magasin.fichier(nomCassette) + ", catalogue " + empreinte;
        }
        return "mode " + configuration.mode() + ", modèle " + modele.nom() + ", catalogue " + empreinte
                + ", tools/call reçus par le témoin : " + temoin.appelsOutil();
    }

    @Override
    public void close() {
        if (temoin != null) {
            temoin.close();
        }
    }
}
