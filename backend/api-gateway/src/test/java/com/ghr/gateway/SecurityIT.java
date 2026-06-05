package com.ghr.gateway;

import com.nimbusds.jose.JWSAlgorithm;
import com.nimbusds.jose.JWSHeader;
import com.nimbusds.jose.crypto.RSASSASigner;
import com.nimbusds.jose.jwk.JWKSet;
import com.nimbusds.jose.jwk.RSAKey;
import com.nimbusds.jose.jwk.gen.RSAKeyGenerator;
import com.nimbusds.jwt.JWTClaimsSet;
import com.nimbusds.jwt.SignedJWT;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.http.HttpStatusCode;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.web.client.RestClient;

import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.Date;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * JWT/JWKS validation at the edge. A local RSA keypair is generated; its public JWK is served from
 * the downstream stub's /jwks endpoint and pointed to via jwk-set-uri. Tokens are Nimbus-signed.
 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
class SecurityIT extends GatewayITBase {

    static final String KID = "test-key";
    static final RSAKey SIGNING_KEY;
    static final RSAKey OTHER_KEY; // not published in JWKS -> bad signature

    static {
        try {
            SIGNING_KEY = new RSAKeyGenerator(2048).keyID(KID).generate();
            OTHER_KEY = new RSAKeyGenerator(2048).keyID(KID).generate();
            String jwks = new JWKSet(SIGNING_KEY.toPublicJWK()).toString();
            DOWNSTREAM.createContext("/jwks", exchange -> {
                byte[] body = jwks.getBytes(StandardCharsets.UTF_8);
                exchange.getResponseHeaders().add("Content-Type", "application/json");
                exchange.sendResponseHeaders(200, body.length);
                try (var os = exchange.getResponseBody()) {
                    os.write(body);
                }
            });
        } catch (Exception e) {
            throw new ExceptionInInitializerError(e);
        }
    }

    @DynamicPropertySource
    static void jwkSetUri(DynamicPropertyRegistry registry) {
        registry.add("spring.security.oauth2.resourceserver.jwt.jwk-set-uri",
                () -> "http://127.0.0.1:" + DOWNSTREAM.getAddress().getPort() + "/jwks");
    }

    @LocalServerPort int port;
    private final RestClient rest = RestClient.create();

    private String token(Instant expiry, RSAKey signer) throws Exception {
        JWTClaimsSet claims = new JWTClaimsSet.Builder()
                .subject("user-123")
                .issueTime(Date.from(Instant.now().minusSeconds(5)))
                .expirationTime(Date.from(expiry))
                .build();
        SignedJWT jwt = new SignedJWT(
                new JWSHeader.Builder(JWSAlgorithm.RS256).keyID(KID).build(), claims);
        jwt.sign(new RSASSASigner(signer));
        return jwt.serialize();
    }

    private int meStatus(String bearer) {
        return rest.get().uri("http://localhost:" + port + "/api/v1/me/watchlist")
                .headers(h -> { if (bearer != null) h.setBearerAuth(bearer); })
                .exchange((req, res) -> res.getStatusCode())
                .value();
    }

    @Test
    void validTokenIsForwardedToDownstream() throws Exception {
        String bearer = token(Instant.now().plusSeconds(300), SIGNING_KEY);
        var resp = rest.get().uri("http://localhost:" + port + "/api/v1/me/watchlist")
                .headers(h -> h.setBearerAuth(bearer))
                .retrieve().toEntity(String.class);
        assertThat(resp.getStatusCode().value()).isEqualTo(200);
        assertThat(resp.getBody()).isEqualTo("stub-ok");
    }

    @Test
    void missingTokenIsRejected() {
        assertThat(meStatus(null)).isEqualTo(401);
    }

    @Test
    void expiredTokenIsRejected() throws Exception {
        assertThat(meStatus(token(Instant.now().minusSeconds(60), SIGNING_KEY))).isEqualTo(401);
    }

    @Test
    void badSignatureIsRejected() throws Exception {
        assertThat(meStatus(token(Instant.now().plusSeconds(300), OTHER_KEY))).isEqualTo(401);
    }
}
