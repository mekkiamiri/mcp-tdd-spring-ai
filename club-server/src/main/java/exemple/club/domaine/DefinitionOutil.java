package exemple.club.domaine;

import java.util.List;

public record DefinitionOutil(String nom, String description, List<ChampOutil> champs) {

    public DefinitionOutil {
        champs = List.copyOf(champs);
    }
}
