package io.github.mekkiamiri.choixoutil.junit;

import java.net.URI;
import java.nio.file.Path;
import java.util.Optional;

import org.junit.jupiter.api.extension.ExtensionContext;

import io.github.mekkiamiri.choixoutil.domaine.Mode;
import io.github.mekkiamiri.choixoutil.modele.FabriqueModele;

record Configuration(Mode mode, URI serveur, Path cassettes, String nomModele, double budget, Optional<Path> journal,
        String systeme, Class<? extends FabriqueModele> moteur) {

    static Configuration depuis(ExtensionContext contexte, ChoixOutil annotation) {
        Mode mode = Mode.depuis(contexte.getConfigurationParameter("choix.mode").orElse(null));
        String serveur = contexte.getConfigurationParameter("choix.serveur").orElse(annotation.serveur());
        if (serveur.isBlank()) {
            throw new IllegalStateException("aucun serveur MCP : renseignez @ChoixOutil(serveur = \"…\") ou -Dchoix.serveur");
        }
        return new Configuration(mode, URI.create(serveur.strip()),
                Path.of(contexte.getConfigurationParameter("choix.cassettes").orElse("src/test/resources/choix")),
                contexte.getConfigurationParameter("choix.modele").orElse("claude-haiku-5-5"),
                Double.parseDouble(contexte.getConfigurationParameter("choix.budget").orElse("0.50")),
                contexte.getConfigurationParameter("choix.journal").map(Path::of), annotation.systeme(),
                contexte.getConfigurationParameter("choix.moteur").<Class<? extends FabriqueModele>>map(Configuration::moteur)
                        .orElse(annotation.moteur()));
    }

    private static Class<? extends FabriqueModele> moteur(String nom) {
        try {
            return Class.forName(nom.strip(), true, Thread.currentThread().getContextClassLoader())
                    .asSubclass(FabriqueModele.class);
        } catch (ClassNotFoundException e) {
            throw new IllegalStateException("moteur introuvable : " + nom, e);
        }
    }
}
