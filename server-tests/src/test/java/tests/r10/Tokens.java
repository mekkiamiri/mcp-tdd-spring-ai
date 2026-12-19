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

final class Tokens {

    static final String RESOURCE = "http://localhost:8080/mcp";
    static final KeyPair KEYS = keys();
    static final WireMockServer AUTHORIZATION_SERVER = authorizationServer();
    static final String ISSUER = AUTHORIZATION_SERVER.baseUrl() + "/default";

    private Tokens() {
    }

    static String token(String issuer, String audience, String scope, Instant expiration) {
        JWTClaimsSet claims = new JWTClaimsSet.Builder().issuer(issuer).audience(audience).subject("fan-42")
                .claim("scope", scope).issueTime(Date.from(Instant.now().minusSeconds(60)))
                .expirationTime(Date.from(expiration)).build();
        SignedJWT jwt = new SignedJWT(new JWSHeader.Builder(JWSAlgorithm.RS256).keyID("club").build(), claims);
        try {
            jwt.sign(new RSASSASigner((RSAPrivateKey) KEYS.getPrivate()));
        } catch (JOSEException e) {
            throw new IllegalStateException(e);
        }
        return jwt.serialize();
    }

    static String valid(String scope) {
        return token(ISSUER, RESOURCE, scope, Instant.now().plusSeconds(600));
    }

    private static KeyPair keys() {
        try {
            KeyPairGenerator generator = KeyPairGenerator.getInstance("RSA");
            generator.initialize(2048);
            return generator.generateKeyPair();
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
    }

    private static WireMockServer authorizationServer() {
        WireMockServer server = new WireMockServer(options().dynamicPort());
        server.start();
        String issuer = server.baseUrl() + "/default";
        String jwks = new JWKSet(new RSAKey.Builder((RSAPublicKey) KEYS.getPublic()).keyUse(KeyUse.SIGNATURE)
                .algorithm(JWSAlgorithm.RS256).keyID("club").build()).toString();
        server.stubFor(get("/default/.well-known/openid-configuration")
                .willReturn(okJson("{\"issuer\":\"" + issuer + "\",\"jwks_uri\":\"" + issuer + "/jwks\"}")));
        server.stubFor(get("/default/jwks").willReturn(okJson(jwks)));
        Runtime.getRuntime().addShutdownHook(new Thread(server::stop));
        return server;
    }
}
