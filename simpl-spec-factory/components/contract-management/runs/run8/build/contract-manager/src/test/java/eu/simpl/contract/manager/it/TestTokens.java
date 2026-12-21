package eu.simpl.contract.manager.it;

import com.nimbusds.jose.JWSAlgorithm;
import com.nimbusds.jose.JWSHeader;
import com.nimbusds.jose.crypto.RSASSASigner;
import com.nimbusds.jose.jwk.JWKSet;
import com.nimbusds.jose.jwk.RSAKey;
import com.nimbusds.jose.jwk.gen.RSAKeyGenerator;
import com.nimbusds.jwt.JWTClaimsSet;
import com.nimbusds.jwt.SignedJWT;
import com.sun.net.httpserver.HttpServer;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.Date;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/** Local token issuer: an RSA key, a JWKS endpoint and signed tokens shaped like the Keycloak ones. */
public final class TestTokens {

    public static final String ISSUER = "http://issuer.test/realms/simpl";
    public static final String AUDIENCE = "contract-manager";
    private static final RSAKey KEY;
    private static final RSAKey OTHER_KEY;
    private static final HttpServer SERVER;

    static {
        try {
            KEY = new RSAKeyGenerator(2048).keyID("test-key").generate();
            OTHER_KEY = new RSAKeyGenerator(2048).keyID("test-key").generate();
            SERVER = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
            byte[] jwks = new JWKSet(KEY.toPublicJWK()).toString().getBytes(StandardCharsets.UTF_8);
            SERVER.createContext("/certs", exchange -> {
                exchange.getResponseHeaders().add("Content-Type", "application/json");
                exchange.sendResponseHeaders(200, jwks.length);
                exchange.getResponseBody().write(jwks);
                exchange.close();
            });
            SERVER.start();
        } catch (Exception e) {
            throw new IllegalStateException(e);
        }
    }

    private TestTokens() {}

    public static String jwksUrl() {
        return "http://127.0.0.1:" + SERVER.getAddress().getPort() + "/certs";
    }

    public static String writer() {
        return token("cm-writer", List.of("CONTRACT_WRITE", "CONTRACT_READ"), AUDIENCE, ISSUER, 300, KEY);
    }

    public static String reader() {
        return token("cm-reader", List.of("CONTRACT_READ"), AUDIENCE, ISSUER, 300, KEY);
    }

    public static String noRole() {
        return token("cm-norole", List.of(), AUDIENCE, ISSUER, 300, KEY);
    }

    public static String expired() {
        return token("cm-writer", List.of("CONTRACT_WRITE"), AUDIENCE, ISSUER, -10, KEY);
    }

    public static String wrongAudience() {
        return token("cm-writer", List.of("CONTRACT_WRITE"), "other", ISSUER, 300, KEY);
    }

    public static String wrongIssuer() {
        return token("cm-writer", List.of("CONTRACT_WRITE"), AUDIENCE, "http://other", 300, KEY);
    }

    public static String wrongKey() {
        return token("cm-writer", List.of("CONTRACT_WRITE"), AUDIENCE, ISSUER, 300, OTHER_KEY);
    }

    static String token(String user, List<String> roles, String audience, String issuer, long lifetime, RSAKey key) {
        try {
            Instant now = Instant.now();
            JWTClaimsSet claims = new JWTClaimsSet.Builder()
                    .issuer(issuer)
                    .subject(UUID.randomUUID().toString())
                    .audience(List.of(audience, "account"))
                    .issueTime(Date.from(now.minusSeconds(5)))
                    .expirationTime(Date.from(now.plusSeconds(lifetime)))
                    .claim("preferred_username", user)
                    .claim("realm_access", Map.of("roles", roles))
                    .build();
            SignedJWT jwt = new SignedJWT(
                    new JWSHeader.Builder(JWSAlgorithm.RS256)
                            .keyID(key.getKeyID())
                            .build(),
                    claims);
            jwt.sign(new RSASSASigner(key));
            return jwt.serialize();
        } catch (Exception e) {
            throw new IllegalStateException(e);
        }
    }
}
