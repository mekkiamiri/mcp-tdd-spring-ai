package io.github.mekkiamiri.choixoutil.modele;

import java.net.URI;

public record ContexteModele(URI serveurTemoin, String systeme, String nomModele, double budget) {
}
