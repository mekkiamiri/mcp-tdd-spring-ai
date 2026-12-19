package exemple.club.securite;

import java.util.Map;

public final class ScopesOutils {

    public static final Map<String, String> PAR_OUTIL = Map.of(
            "chercher_match", "billets:lire",
            "programme_stade", "billets:lire",
            "rembourser_billet", "billets:rembourser",
            "echanger_billet", "billets:echanger",
            "transferer_billet", "billets:echanger",
            "service_billet", "billets:rembourser");

    private ScopesOutils() {
    }
}
