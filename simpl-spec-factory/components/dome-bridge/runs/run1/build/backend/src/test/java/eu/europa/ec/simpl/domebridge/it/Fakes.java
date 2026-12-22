package eu.europa.ec.simpl.domebridge.it;

import com.nimbusds.jose.JOSEException;
import com.nimbusds.jose.JWSAlgorithm;
import com.nimbusds.jose.JWSHeader;
import com.nimbusds.jose.crypto.RSASSASigner;
import com.nimbusds.jose.jwk.JWKSet;
import com.nimbusds.jose.jwk.RSAKey;
import com.nimbusds.jose.jwk.gen.RSAKeyGenerator;
import com.nimbusds.jwt.JWTClaimsSet;
import com.nimbusds.jwt.SignedJWT;
import com.sun.net.httpserver.HttpServer;
import java.io.IOException;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.Date;
import java.util.List;
import java.util.Map;

/** A small Identity Provider: signs tokens, serves its keys, and gives the Bridge its own token. */
final class Fakes {

    static final String ISSUER = "https://idp.example/realms/simpl";
    static final RSAKey KEY = newKey();
    private static final Map<String, List<String>> ROLES = Map.of(
            "fm1", List.of("FEDERATION_MANAGER"),
            "fm2", List.of("FEDERATION_MANAGER"),
            "qma1", List.of("QUERY_MAPPER_ADAPTER"),
            "publisher1", List.of("dome-publisher"),
            "norole1", List.of());

    private Fakes() {}

    static HttpServer startIdentityProvider() {
        try {
            HttpServer server = HttpServer.create(new InetSocketAddress("localhost", 0), 0);
            serve(server, "/keys", new JWKSet(KEY.toPublicJWK()).toString());
            serve(server, "/token", "{\"access_token\":\"bridge-token\",\"expires_in\":300}");
            server.start();
            return server;
        } catch (IOException e) {
            throw new IllegalStateException(e);
        }
    }

    static String token(String user) {
        return token(user, ISSUER, Instant.now().plusSeconds(300), KEY);
    }

    static String token(String user, String issuer, Instant expiry, RSAKey key) {
        SignedJWT jwt = new SignedJWT(
                new JWSHeader.Builder(JWSAlgorithm.RS256).keyID(KEY.getKeyID()).build(),
                new JWTClaimsSet.Builder()
                        .issuer(issuer)
                        .subject("subject-of-" + user)
                        .claim("preferred_username", user)
                        .claim("realm_access", Map.of("roles", ROLES.get(user)))
                        .expirationTime(Date.from(expiry))
                        .build());
        try {
            jwt.sign(new RSASSASigner(key));
        } catch (JOSEException e) {
            throw new IllegalStateException(e);
        }
        return jwt.serialize();
    }

    static RSAKey newKey() {
        try {
            return new RSAKeyGenerator(2048).keyID("test").generate();
        } catch (JOSEException e) {
            throw new IllegalStateException(e);
        }
    }

    private static void serve(HttpServer server, String path, String body) {
        server.createContext(path, exchange -> {
            byte[] bytes = body.getBytes(StandardCharsets.UTF_8);
            exchange.getResponseHeaders().add("Content-Type", "application/json");
            exchange.sendResponseHeaders(200, bytes.length);
            exchange.getResponseBody().write(bytes);
            exchange.close();
        });
    }
}
