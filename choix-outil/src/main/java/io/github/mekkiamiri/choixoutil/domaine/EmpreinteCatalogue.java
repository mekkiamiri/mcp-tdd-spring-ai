package io.github.mekkiamiri.choixoutil.domaine;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.Comparator;
import java.util.HexFormat;
import java.util.List;
import java.util.Locale;

public record EmpreinteCatalogue(String valeur) {

    private static final char SEPARATEUR_CHAMP = '\u001F';
    private static final char SEPARATEUR_OUTIL = '\u001E';

    public EmpreinteCatalogue {
        if (valeur == null || !valeur.matches("[0-9a-fA-F]{64}")) {
            throw new IllegalArgumentException("empreinte invalide : " + valeur);
        }
        valeur = valeur.toLowerCase(Locale.ROOT);
    }

    public static EmpreinteCatalogue de(List<OutilDecrit> outils) {
        StringBuilder texte = new StringBuilder();
        outils.stream().sorted(Comparator.comparing(OutilDecrit::nom)).forEach(outil -> texte.append(outil.nom())
                .append(SEPARATEUR_CHAMP).append(outil.description()).append(SEPARATEUR_CHAMP).append(outil.schema())
                .append(SEPARATEUR_OUTIL));
        try {
            byte[] hache = MessageDigest.getInstance("SHA-256").digest(texte.toString().getBytes(StandardCharsets.UTF_8));
            return new EmpreinteCatalogue(HexFormat.of().formatHex(hache));
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
    }

    public String abregee() {
        return valeur.substring(0, 12);
    }

    @Override
    public String toString() {
        return abregee();
    }
}
