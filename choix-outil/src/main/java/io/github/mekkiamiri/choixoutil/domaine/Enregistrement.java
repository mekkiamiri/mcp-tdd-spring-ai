package io.github.mekkiamiri.choixoutil.domaine;

import java.time.LocalDate;
import java.util.List;

public record Enregistrement(EmpreinteCatalogue empreinte, String modele, LocalDate date, List<Choix> choix) {

    public Enregistrement {
        choix = List.copyOf(choix);
    }
}
