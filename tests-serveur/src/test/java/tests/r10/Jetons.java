package tests.r10;

import static com.github.tomakehurst.wiremock.client.WireMock.get;
import static com.github.tomakehurst.wiremock.client.WireMock.okJson;
import static com.github.tomakehurst.wiremock.core.WireMockConfiguration.options;

import java.security.KeyPair;
import java.security.KeyPairGenerator;
import java.security.NoSuchAlgorithmException;
import java.security.interfaces.RSAPrivateKey;
import java.security.interfaces.RSAPublicKey;
import java.time.Instant;
import java.util.Date;

import com.github.tomakehurst.wiremock.WireMockServer;

import com.nimbusds.jose.JOSEException;
import com.nimbusds.jose.JWSAlgorithm;
import com.nimbusds.jose.JWSHeader;
import com.nimbusds.jose.crypto.RSASSASigner;
import com.nimbusds.jose.jwk.JWKSet;
import com.nimbusds.jose.jwk.KeyUse;
import com.nimbusds.jose.jwk.RSAKey;
import com.nimbusds.jwt.JWTClaimsSet;
import com.nimbusds.jwt.SignedJWT;

final class Jetons {

    static final String RESSOURCE = "http://localhost:8080/mcp";
    static final KeyPair CLES = cles();
    static final WireMockServer SERVEUR_AUTORISATION = serveurAutorisation();
    static final String EMETTEUR = SERVEUR_AUTORISATION.baseUrl() + "/default";

    private Jetons() {
    }

    static String jeton(String emetteur, String audience, String scope, Instant expiration) {
        JWTClaimsSet revendications = new JWTClaimsSet.Builder().issuer(emetteur).audience(audience).subject("supporter-42")
                .claim("scope", scope).issueTime(Date.from(Instant.now().minusSeconds(60)))
                .expirationTime(Date.from(expiration)).build();
        SignedJWT jwt = new SignedJWT(new JWSHeader.Builder(JWSAlgorithm.RS256).keyID("club").build(), revendications);
        try {
            jwt.sign(new RSASSASigner((RSAPrivateKey) CLES.getPrivate()));
        } catch (JOSEException e) {
            throw new IllegalStateException(e);
        }
        return jwt.serialize();
    }

    static String valide(String scope) {
        return jeton(EMETTEUR, RESSOURCE, scope, Instant.now().plusSeconds(600));
    }

    private static KeyPair cles() {
        try {
            KeyPairGenerator generateur = KeyPairGenerator.getInstance("RSA");
            generateur.initialize(2048);
            return generateur.generateKeyPair();
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
    }

    private static WireMockServer serveurAutorisation() {
        WireMockServer serveur = new WireMockServer(options().dynamicPort());
        serveur.start();
        String emetteur = serveur.baseUrl() + "/default";
        String jwks = new JWKSet(new RSAKey.Builder((RSAPublicKey) CLES.getPublic()).keyUse(KeyUse.SIGNATURE)
                .algorithm(JWSAlgorithm.RS256).keyID("club").build()).toString();
        serveur.stubFor(get("/default/.well-known/openid-configuration")
                .willReturn(okJson("{\"issuer\":\"" + emetteur + "\",\"jwks_uri\":\"" + emetteur + "/jwks\"}")));
        serveur.stubFor(get("/default/jwks").willReturn(okJson(jwks)));
        Runtime.getRuntime().addShutdownHook(new Thread(serveur::stop));
        return serveur;
    }
}
