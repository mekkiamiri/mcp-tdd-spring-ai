package exemple.club.domaine;

import java.util.Arrays;

public enum VersionCatalogue {
    V1("v1", "1.0.0"),
    V1_1("v1.1", "1.1.0"),
    V2("v2", "2.0.0"),
    V3("v3", "3.0.0"),
    V1_NEUTRE("v1-neutre", "1.0.1"),
    V1_1_BIS("v1.1-bis", "1.1.1"),
    V1_1_DISCRET("v1.1-discret", "1.1.2"),
    V4("v4", "4.0.0");

    private final String code;
    private final String numero;

    VersionCatalogue(String code, String numero) {
        this.code = code;
        this.numero = numero;
    }

    public String numero() {
        return numero;
    }

    public static VersionCatalogue depuis(String code) {
        return Arrays.stream(values()).filter(v -> v.code.equalsIgnoreCase(code)).findFirst()
                .orElseThrow(() -> new IllegalArgumentException("Version de catalogue inconnue : " + code));
    }
}
