package io.github.mekkiamiri.choixoutil.mcp;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalStateException;

import java.net.URI;

import org.junit.jupiter.api.Test;

class LecteurCatalogueTest {

    @Test
    void une_reponse_en_flux_sse_est_lue() {
        String flux = "event: message\nid: 1\ndata: {\"jsonrpc\":\"2.0\",\"id\":\"autre\",\"result\":{}}\n\n"
                + "data: {\"jsonrpc\":\"2.0\",\"id\":\"liste\",\"result\":{\"tools\":[]}}\n\n";
        assertThat(LecteurCatalogue.message("text/event-stream", flux, "liste").path("result").has("tools")).isTrue();
    }

    @Test
    void une_reponse_json_est_lue() {
        assertThat(LecteurCatalogue.message("application/json; charset=utf-8",
                "{\"jsonrpc\":\"2.0\",\"id\":\"liste\",\"result\":{\"tools\":[]}}", "liste").path("id").asString())
                .isEqualTo("liste");
    }

    @Test
    void une_erreur_json_rpc_est_signalee() {
        assertThatIllegalStateException().isThrownBy(() -> LecteurCatalogue.message("application/json",
                "{\"jsonrpc\":\"2.0\",\"id\":\"liste\",\"error\":{\"code\":-32601,\"message\":\"inconnue\"}}", "liste"))
                .withMessage("le serveur MCP refuse liste : inconnue");
        assertThatIllegalStateException().isThrownBy(() -> LecteurCatalogue.message("text/event-stream",
                "data: {\"jsonrpc\":\"2.0\",\"id\":\"x\"}\n\n", "liste"))
                .withMessage("aucune réponse à liste dans le flux du serveur MCP");
    }

    @Test
    void un_serveur_injoignable_est_signale_avec_son_adresse() {
        assertThatIllegalStateException().isThrownBy(() -> new LecteurCatalogue(URI.create("http://127.0.0.1:1/mcp")).toolsList())
                .withMessageStartingWith("serveur MCP injoignable : http://127.0.0.1:1/mcp");
    }
}
